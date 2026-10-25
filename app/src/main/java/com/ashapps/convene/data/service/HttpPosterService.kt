package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.Poster
import com.ashapps.convene.data.model.PosterAttachmentDownload
import com.ashapps.convene.data.model.PosterAttachmentKind
import com.ashapps.convene.data.model.PosterComment
import com.ashapps.convene.data.model.PosterDraft
import com.ashapps.convene.data.model.PosterStatus
import com.ashapps.convene.data.model.PosterType
import com.ashapps.convene.data.remote.AddPosterReviewersRequest
import com.ashapps.convene.data.remote.ConfirmAttachmentRequest
import com.ashapps.convene.data.remote.CreatePosterRequest
import com.ashapps.convene.data.remote.ObjectStoreUploader
import com.ashapps.convene.data.remote.PatchPosterRequest
import com.ashapps.convene.data.remote.PosterApi
import com.ashapps.convene.data.remote.PosterCommentRequest
import com.ashapps.convene.data.remote.PresignAttachmentRequest
import com.ashapps.convene.data.remote.RejectPosterRequest
import com.ashapps.convene.data.remote.requireDirectUploadSize
import com.ashapps.convene.data.remote.toApiInstant
import com.ashapps.convene.data.remote.toPoster
import com.ashapps.convene.data.remote.toPosterAttachmentDownload
import com.ashapps.convene.data.remote.toPosterComment
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpPosterService @Inject constructor(
    private val posterApi: PosterApi,
    private val api: ApiHandler,
    private val objectStore: ObjectStoreUploader,
) : PosterService {

    override suspend fun fetchPosters(
        venueId: UUID?,
        eventId: UUID?,
        status: PosterStatus?,
        posterType: PosterType?,
        q: String?,
    ): List<Poster> = api.runCatching {
        api.unwrap(
            posterApi.list(
                venueId = venueId?.toString(),
                eventId = eventId?.toString(),
                status = status?.name,
                posterType = posterType?.name,
                q = q?.trim()?.ifBlank { null },
            ),
        ).posters.map { it.toPoster() }
    }

    override suspend fun fetchPoster(id: UUID): Poster = api.runCatching {
        api.unwrap(posterApi.get(id.toString())).toPoster()
    }

    override suspend fun createPoster(draft: PosterDraft, requestedBy: String): Poster = api.runCatching {
        require(draft.title.isNotBlank()) { "Title is required." }
        api.unwrap(
            posterApi.create(
                CreatePosterRequest(
                    title = draft.title.trim(),
                    details = draft.details.trim().ifBlank { null },
                    posterType = draft.posterType.name,
                    audienceType = draft.audienceType,
                    venueId = draft.venueId?.toString(),
                    eventId = draft.eventId?.toString(),
                    assignedDesigner = draft.assignedDesigner?.trim()?.ifBlank { null },
                    dueAt = draft.dueAt?.toApiInstant(),
                ),
            ),
        ).toPoster()
    }

    override suspend fun updatePoster(id: UUID, draft: PosterDraft): Poster = api.runCatching {
        require(draft.title.isNotBlank()) { "Title is required." }
        api.unwrap(
            posterApi.update(
                id = id.toString(),
                body = PatchPosterRequest(
                    title = draft.title.trim(),
                    details = draft.details.trim().ifBlank { null },
                    posterType = draft.posterType.name,
                    audienceType = draft.audienceType,
                    assignedDesigner = draft.assignedDesigner?.trim()?.ifBlank { null },
                    dueAt = draft.dueAt?.toApiInstant(),
                ),
            ),
        ).toPoster()
    }

    override suspend fun submitPoster(id: UUID): Poster = api.runCatching {
        api.unwrap(posterApi.submit(id.toString())).toPoster()
    }

    override suspend fun approvePoster(id: UUID): Poster = api.runCatching {
        api.unwrap(posterApi.approve(id.toString())).toPoster()
    }

    override suspend fun rejectPoster(id: UUID, reason: String): Poster = api.runCatching {
        require(reason.isNotBlank()) { "Rejection reason is required." }
        api.unwrap(
            posterApi.reject(id.toString(), RejectPosterRequest(reason.trim())),
        ).toPoster()
    }

    override suspend fun cancelPoster(id: UUID): Poster = api.runCatching {
        api.unwrap(posterApi.cancel(id.toString())).toPoster()
    }

    override suspend fun addComment(id: UUID, body: String, authorName: String): PosterComment =
        api.runCatching {
            require(body.isNotBlank()) { "Comment cannot be empty." }
            api.unwrap(
                posterApi.addComment(id.toString(), PosterCommentRequest(body.trim())),
            ).toPosterComment()
        }

    override suspend fun fetchVersions(id: UUID): List<Poster> = api.runCatching {
        api.unwrap(posterApi.listVersions(id.toString())).versions.map { it.toPoster() }
    }

    override suspend fun uploadAttachment(
        id: UUID,
        bytes: ByteArray,
        fileName: String,
        mimeType: String?,
        kind: PosterAttachmentKind,
        dimensions: String?,
    ): Poster = api.runCatching {
        requireDirectUploadSize(bytes)
        val contentType = mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
        val dims = dimensions?.trim()?.ifBlank { null }
        val lineageId = id.toString()
        val presign = api.unwrap(
            posterApi.presignAttachment(
                id = lineageId,
                body = PresignAttachmentRequest(
                    name = fileName,
                    kind = kind.name,
                    contentType = contentType,
                    dimensions = dims,
                ),
            ),
        )
        objectStore.put(
            url = presign.url,
            headers = presign.headers,
            bytes = bytes,
            fallbackContentType = contentType,
        )
        api.unwrap(
            posterApi.confirmAttachment(
                id = lineageId,
                body = ConfirmAttachmentRequest(
                    attachmentId = presign.attachmentId,
                    storageKey = presign.storageKey,
                    name = fileName,
                    kind = kind.name,
                    contentType = contentType,
                    dimensions = dims,
                ),
            ),
        ).toPoster()
    }

    override suspend fun refreshAttachmentDownload(
        lineageId: UUID,
        attachmentId: UUID,
    ): PosterAttachmentDownload = api.runCatching {
        api.unwrap(
            posterApi.refreshAttachment(lineageId.toString(), attachmentId.toString()),
        ).toPosterAttachmentDownload()
    }

    override suspend fun addReviewers(id: UUID, userIds: List<UUID>): Poster = api.runCatching {
        require(userIds.isNotEmpty()) { "Select at least one reviewer." }
        api.unwrap(
            posterApi.addReviewers(
                id.toString(),
                AddPosterReviewersRequest(userIds.map { it.toString() }),
            ),
        ).toPoster()
    }

    override suspend fun removeReviewer(id: UUID, userId: UUID): Poster = api.runCatching {
        api.unwrap(posterApi.removeReviewer(id.toString(), userId.toString())).toPoster()
    }
}
