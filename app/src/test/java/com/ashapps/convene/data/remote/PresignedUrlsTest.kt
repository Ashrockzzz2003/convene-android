package com.ashapps.convene.data.remote

import com.ashapps.convene.data.model.ApprovalReviewerKind
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresignedUrlsTest {
    @Test
    fun rewritePresignedHost_rewritesLocalhostAndLoopback() {
        assertEquals(
            "http://10.0.2.2:9000/bucket/key",
            rewritePresignedHost("http://localhost:9000/bucket/key"),
        )
        assertEquals(
            "http://10.0.2.2:9000/bucket/key",
            rewritePresignedHost("http://127.0.0.1:9000/bucket/key"),
        )
        assertEquals(
            "https://cdn.example/x",
            rewritePresignedHost("https://cdn.example/x"),
        )
    }

    @Test
    fun preparePresignedUrl_keepsSignedHostHeader() {
        val prepared = preparePresignedUrl("http://localhost:9000/bucket/key?X-Amz-SignedHeaders=host")
        assertEquals("http://10.0.2.2:9000/bucket/key?X-Amz-SignedHeaders=host", prepared?.url)
        assertEquals("localhost:9000", prepared?.signedHostHeader)

        val remote = preparePresignedUrl("https://cdn.example/x")
        assertEquals("https://cdn.example/x", remote?.url)
        assertNull(remote?.signedHostHeader)
    }

    @Test
    fun rewriteLoopbackPresignedRequest_rewritesUrlAndPreservesHostHeader() {
        val original = Request.Builder()
            .url("http://localhost:9000/convene-devutil/poster/x.png?X-Amz-SignedHeaders=host")
            .get()
            .build()
        val rewritten = rewriteLoopbackPresignedRequest(original)
        assertEquals("10.0.2.2", rewritten.url.host)
        assertEquals(9000, rewritten.url.port)
        assertEquals("localhost:9000", rewritten.header("Host"))
        assertTrue(rewritten.url.queryParameter("X-Amz-SignedHeaders") == "host")
    }

    @Test
    fun rewriteLoopbackPresignedRequest_leavesRemoteHostsAlone() {
        val original = Request.Builder()
            .url("https://cdn.example/art.png")
            .get()
            .build()
        val rewritten = rewriteLoopbackPresignedRequest(original)
        assertEquals(original.url, rewritten.url)
        assertNull(rewritten.header("Host"))
    }

    @Test
    fun rewriteLoopbackPresignedRequest_skipsWhenDisabled() {
        val original = Request.Builder()
            .url("http://localhost:9000/bucket/key")
            .get()
            .build()
        val unchanged = rewriteLoopbackPresignedRequest(original, rewriteLoopback = false)
        assertEquals(original.url, unchanged.url)
        assertNull(unchanged.header("Host"))
    }

    @Test
    fun isPresignedExpired_respectsTimestamp() {
        assertTrue(isPresignedExpired(1_000L, nowMillis = 2_000L))
        assertFalse(isPresignedExpired(3_000L, nowMillis = 2_000L))
        assertFalse(isPresignedExpired(null, nowMillis = 2_000L))
    }

    @Test
    fun approvalKinds_mapPosterAndProcurementVocab() {
        assertEquals(ApprovalReviewerKind.PR_ADMIN, "PR_ADMIN".toApprovalReviewerKind())
        assertEquals(ApprovalReviewerKind.MANDATORY, "MANDATORY".toApprovalReviewerKind())
        assertEquals(ApprovalReviewerKind.OPTIONAL, "OPTIONAL".toApprovalReviewerKind())
        assertTrue(ApprovalReviewerKind.PR_ADMIN.isMandatoryLike)
        assertTrue(ApprovalReviewerKind.MANDATORY.isMandatoryLike)
        assertTrue(ApprovalReviewerKind.OPTIONAL.isOptionalLike)
    }
}
