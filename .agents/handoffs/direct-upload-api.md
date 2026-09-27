# Handoff: Direct uploads (bills + poster attachments)

**Mounts:** `/procurement`, `/poster`  
**Backend:** convene-platform Tx/upload hardening — multipart product uploads **removed**.  
**Goal:** Android must stop sending file bytes through the API. Use presign → PUT to object store → confirm.

## Kickoff (paste into Agent)

> Read `.agents/handoffs/direct-upload-api.md`. Replace multipart uploads for bills and poster attachments with: (1) JSON presign, (2) HTTP PUT of file bytes to returned URL with returned headers, (3) JSON confirm. Update `ApiInterfaces`, DTOs, remote services, ViewModels, and `HttpApiJourneyTest`. Keep `GET …/attachment/{id}` refresh. Keep `USE_MOCK_API` mocks green. Do not change submit/approve/list flows beyond call-site wiring.

---

## Why

API no longer accepts:

- `POST /procurement/{id}/bills` (`multipart/form-data`)
- `POST /poster/{id}/attachment` (`multipart/form-data`)

Those calls will 404 / fail ACL. Download/list/submit/approve are unchanged.

---

## New flow (both domains)

```text
1. POST …/presign   (JSON, cookie auth, Content-Type: application/json)
2. PUT  <url>       (file bytes; apply headers from presign response; NO convene cookie)
3. POST …/confirm   (JSON; cookie auth)
```

Object-store PUT is **not** under `/api/v1`. Use OkHttp (or similar) directly. Forward **every** header from `headers` on the PUT (typically `Content-Type`). URL may be Neon/S3-compatible host — do **not** rewrite Host the way you do for some download URLs unless the app already rewrites that host for RustFS/Neon.

Max size enforced on confirm: **25 MiB**.

---

## Bills

### Presign

`POST /api/v1/procurement/{procurementId}/bills/presign`

```json
{
  "file_name": "receipt.pdf",
  "file_type": "application/pdf",
  "amount_cents": 15000
}
```

`amount_cents` optional on presign (ignored for storage; pass again on confirm).

**Response `data`:**

```json
{
  "bill_id": "…",
  "storage_key": "procurement/{procurementId}/bills/{bill_id}_receipt.pdf",
  "url": "https://…",
  "method": "PUT",
  "headers": { "Content-Type": ["application/pdf"] },
  "expires_at": "…"
}
```

### Confirm

`POST /api/v1/procurement/{procurementId}/bills/confirm` → **201**

```json
{
  "bill_id": "…",
  "file_name": "receipt.pdf",
  "file_type": "application/pdf",
  "amount_cents": 15000
}
```

- `bill_id` / `file_name` must match what was used at presign (storage key is derived as  
  `procurement/{id}/bills/{bill_id}_{file_name}`).
- Response is the same bill DTO shape as the old multipart upload.

### Android touch points

- `ProcurementApi.uploadBill` multipart → `presignBill` + `confirmBill`
- Finance upload service / ViewModel that builds `MultipartBody`
- `HttpApiJourneyTest` asserts multipart → assert three-step flow

---

## Poster attachments

### Presign

`POST /api/v1/poster/{lineageId}/attachment/presign`

```json
{
  "name": "art.png",
  "kind": "IMAGE",
  "content_type": "image/png",
  "dimensions": "1080x1920"
}
```

`kind`: `IMAGE` | `PDF` | `VECTOR` (default IMAGE if omitted server-side).  
`dimensions` optional.

**Response `data`:**

```json
{
  "attachment_id": "…",
  "storage_key": "poster/{lineage}/v{n}/…",
  "url": "https://…",
  "method": "PUT",
  "headers": { "Content-Type": ["image/png"] },
  "expires_at": "…",
  "name": "art.png",
  "kind": "IMAGE",
  "content_type": "image/png",
  "dimensions": "1080x1920"
}
```

### Confirm

`POST /api/v1/poster/{lineageId}/attachment/confirm` → **201**

```json
{
  "attachment_id": "…",
  "storage_key": "…",
  "name": "art.png",
  "kind": "IMAGE",
  "content_type": "image/png",
  "dimensions": "1080x1920"
}
```

- Echo `attachment_id` + `storage_key` from presign (confirm rejects keys outside `poster/{lineage}/`).
- Response is full **poster DTO** (version bump + attachment list), same as old multipart upload.
- Still copies prior attachments onto the new version server-side.

### Unchanged

- `GET /poster/{id}/attachment/{attachmentId}` — refresh presigned **download** URL
- Version list / get / submit / approve / cancel

### Android touch points

- `PosterApi.uploadAttachment` multipart → `presignAttachment` + `confirmAttachment`
- Poster upload ViewModel / Coil pickers
- Journey tests for multipart artwork upload

---

## Retrofit sketch

```kotlin
@POST("procurement/{id}/bills/presign")
suspend fun presignBill(
    @Path("id") id: String,
    @Body body: PresignBillRequest,
): Response<ApiEnvelope<PresignBillResponse>>

@POST("procurement/{id}/bills/confirm")
suspend fun confirmBill(
    @Path("id") id: String,
    @Body body: ConfirmBillRequest,
): Response<ApiEnvelope<ApiProcurementBillDto>>

@POST("poster/{id}/attachment/presign")
suspend fun presignAttachment(
    @Path("id") id: String,
    @Body body: PresignAttachmentRequest,
): Response<ApiEnvelope<PresignAttachmentResponse>>

@POST("poster/{id}/attachment/confirm")
suspend fun confirmAttachment(
    @Path("id") id: String,
    @Body body: ConfirmAttachmentRequest,
): Response<ApiEnvelope<ApiPosterDto>>
```

PUT helper (separate client, no session cookie required):

```kotlin
fun putObject(url: String, headers: Map<String, List<String>>, bytes: ByteArray, contentType: String)
```

Apply each entry in `headers`; if empty, set `Content-Type` from request.

---

## Checklist

- [x] Remove `@Multipart` bill + poster upload methods
- [x] Add DTOs + Retrofit endpoints for presign/confirm
- [x] Shared PUT-to-URL helper (OkHttp)
- [x] Wire Finance bill upload UI
- [x] Wire Poster artwork upload UI
- [x] Update mocks under `USE_MOCK_API`
- [x] Update `HttpApiJourneyTest` (no multipart assertions for these paths)
- [x] Smoke against local or hosted API: pick file → see bill/poster after confirm
- [x] Confirm download/open still works (FileProvider / Coil)

## Out of scope

- Reverting to multipart on the API
- Orphan object GC
- Changing submit/approve ACL or stage_assignees
- iOS
