package com.ashapps.convene.ui.transport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.CabRequest
import com.ashapps.convene.data.model.CabRequestDraft
import com.ashapps.convene.data.model.ChangeRequestIntent
import com.ashapps.convene.data.model.LegSchedule
import com.ashapps.convene.data.model.LegStatus
import com.ashapps.convene.data.model.SelfAccommodationState
import com.ashapps.convene.data.model.SelfAccommodationStatus
import com.ashapps.convene.data.model.StayRequestDraft
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.data.service.AccommodationService
import com.ashapps.convene.data.service.TransportService
import com.ashapps.convene.di.ConveneSession
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GuestTripUiState(
    /** True until the first answer from the server (so the empty state never flashes). */
    val initialLoading: Boolean = true,
    val refreshing: Boolean = false,
    val request: CabRequest? = null,
    val loadError: String? = null,
    val booking: Boolean = false,
    val bookingError: String? = null,
    val guestName: String = "",
    val guestEmail: String = "",
    /** First name for the greeting: the booking's name wins over one guessed from the email. */
    val firstName: String = "",
    /** Adding, moving or cancelling a leg of the active trip. */
    val updating: Boolean = false,
    val updateError: String? = null,
    /** One-shot confirmation for a snackbar; cleared via [GuestTripViewModel.consumeNotice]. */
    val notice: String? = null,
    val stay: SelfAccommodationStatus = SelfAccommodationStatus(SelfAccommodationState.NOT_REQUESTED),
    val stayLoading: Boolean = true,
    val stayRequesting: Boolean = false,
    val stayError: String? = null,
)

@HiltViewModel
class GuestTripViewModel @Inject constructor(
    private val service: TransportService,
    private val stayService: AccommodationService,
    private val session: ConveneSession,
) : ViewModel() {
    private val _state = MutableStateFlow(GuestTripUiState())
    val state = _state.asStateFlow()

    init {
        session.currentUser.value?.let { user ->
            val name = user.displayName?.takeIf { it.isNotBlank() } ?: nameFromEmail(user.email)
            _state.update { it.copy(guestName = name, guestEmail = user.email, firstName = name.firstWord()) }
        }
        load()
        loadStay()
    }

    private fun nameFromEmail(email: String): String =
        email.substringBefore('@')
            .split('.', '_', '-', '+')
            .filter { part -> part.any { it.isLetter() } }
            .joinToString(" ") { part -> part.lowercase().replaceFirstChar { it.uppercase() } }

    private fun String.firstWord() = trim().substringBefore(' ')

    private fun GuestTripUiState.withRequest(mine: CabRequest?) = copy(
        request = mine,
        guestName = mine?.guestName?.takeIf { it.isNotBlank() } ?: guestName,
        firstName = mine?.guestName?.takeIf { it.isNotBlank() }?.firstWord() ?: firstName,
    )

    /** [quiet] refreshes in the background without the top-bar spinner or error banners. */
    fun load(quiet: Boolean = false): Job = viewModelScope.launch {
        if (!quiet) _state.update { it.copy(refreshing = true) }
        try {
            val mine = service.fetchMine()
            _state.update {
                it.withRequest(mine).copy(initialLoading = false, refreshing = false, loadError = null)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _state.update {
                it.copy(
                    initialLoading = false,
                    refreshing = false,
                    loadError = if (quiet && it.request != null) it.loadError else error.message("Couldn’t load your trip."),
                )
            }
        }
    }

    fun book(draft: CabRequestDraft, onBooked: () -> Unit) {
        if (_state.value.booking) return
        viewModelScope.launch {
            _state.update { it.copy(booking = true, bookingError = null) }
            try {
                val created = service.createMine(draft)
                _state.update {
                    it.withRequest(created).copy(
                        booking = false,
                        loadError = null,
                        notice = "Request sent. Your driver’s details will show here once assigned.",
                    )
                }
                onBooked()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = error.message("Couldn’t send your request. Try again.")
                if (message.contains("active cab request", ignoreCase = true)) {
                    _state.update {
                        it.copy(booking = false, notice = "You already have a trip booked — here it is.")
                    }
                    load(quiet = true)
                    onBooked()
                } else {
                    _state.update { it.copy(booking = false, bookingError = message) }
                }
            }
        }
    }

    /** Add [leg] to the trip, or move/rebook it while it has no driver. */
    fun scheduleLeg(leg: TransportLeg, schedule: LegSchedule, onDone: () -> Unit) {
        val before = _state.value.request?.leg(leg)
        val adding = before == null || before.status == LegStatus.CANCELLED
        updateTrip(leg, onDone, call = { service.scheduleMine(leg, schedule) }) { _ ->
            val whenText = tripWhenPhrase(schedule.expectedAt, System.currentTimeMillis())
            if (adding) {
                "${leg.title()} booked for $whenText. Your driver’s details will show here once assigned."
            } else {
                "${leg.title()} moved to $whenText."
            }
        }
    }

    fun cancelLeg(leg: TransportLeg, reason: String, onDone: () -> Unit) =
        updateTrip(leg, onDone, call = { service.cancelMine(leg, reason) }) { stillActive ->
            if (stillActive) {
                "${leg.title()} cancelled. Your ${leg.other().noun()} is still booked."
            } else {
                "Trip cancelled. You can book a new one anytime."
            }
        }

    fun requestChange(
        leg: TransportLeg,
        intent: ChangeRequestIntent,
        message: String,
        proposed: LegSchedule?,
        onDone: () -> Unit,
    ) = updateTrip(
        leg,
        onDone,
        call = { service.requestChangeMine(leg, intent, message, proposed) },
    ) {
        when (intent) {
            ChangeRequestIntent.CANCEL -> "Asked the desk to cancel your ${leg.noun()}."
            ChangeRequestIntent.RESCHEDULE -> "Asked the desk to move your ${leg.noun()}."
        }
    }

    fun withdrawChange(leg: TransportLeg, onDone: () -> Unit = {}) = updateTrip(
        leg,
        onDone,
        call = { service.withdrawChangeMine(leg) },
    ) { "Change request withdrawn." }

    private fun updateTrip(
        leg: TransportLeg,
        onDone: () -> Unit,
        call: suspend () -> CabRequest,
        notice: (stillActive: Boolean) -> String,
    ) {
        if (_state.value.updating) return
        viewModelScope.launch {
            _state.update { it.copy(updating = true, updateError = null) }
            try {
                val updated = call()
                // Mirrors GET /transport/self, which drops the request once nothing is left to ride.
                val active = updated.takeIf { it.hasOpenLeg() }
                _state.update {
                    it.withRequest(active).copy(updating = false, loadError = null, notice = notice(active != null))
                }
                onDone()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = error.message("Couldn’t update your trip. Try again.")
                if (message.contains("already has a driver", ignoreCase = true)) {
                    _state.update {
                        it.copy(
                            updating = false,
                            notice = "A driver was just assigned to your ${leg.noun()}. " +
                                "The transport desk can help with changes now.",
                        )
                    }
                    load(quiet = true)
                    onDone()
                } else {
                    _state.update { it.copy(updating = false, updateError = message) }
                }
            }
        }
    }

    private fun CabRequest.hasOpenLeg() = trips().any { it.trip.status.isOpen }

    fun clearUpdateError() = _state.update { it.copy(updateError = null) }

    fun clearBookingError() = _state.update { it.copy(bookingError = null) }

    fun consumeNotice() = _state.update { it.copy(notice = null) }

    fun loadStay(quiet: Boolean = false): Job = viewModelScope.launch {
        if (!quiet) _state.update { it.copy(stayLoading = it.stay.state == SelfAccommodationState.NOT_REQUESTED && it.stay.poolName == null) }
        try {
            val stay = stayService.fetchMyStatus()
            _state.update { it.copy(stay = stay, stayLoading = false, stayError = null) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _state.update {
                it.copy(
                    stayLoading = false,
                    stayError = if (quiet) it.stayError else error.message("Couldn’t load your stay."),
                )
            }
        }
    }

    fun requestStay(draft: StayRequestDraft, onDone: () -> Unit) {
        if (_state.value.stayRequesting) return
        viewModelScope.launch {
            _state.update { it.copy(stayRequesting = true, stayError = null) }
            try {
                stayService.requestStay(draft)
                val stay = stayService.fetchMyStatus()
                _state.update {
                    it.copy(
                        stay = stay,
                        stayRequesting = false,
                        stayError = null,
                        notice = "Stay request sent. The desk will assign a room.",
                    )
                }
                onDone()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        stayRequesting = false,
                        stayError = error.message("Couldn’t send your stay request. Try again."),
                    )
                }
            }
        }
    }

    fun clearStayError() = _state.update { it.copy(stayError = null) }

    private fun Exception.message(fallback: String): String = when (this) {
        is ApiException -> failure.userMessage
        is IllegalArgumentException -> message ?: fallback
        else -> fallback
    }
}
