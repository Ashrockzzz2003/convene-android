package com.ashapps.convene.api

/**
 * Mirror of backend `config/errors/err_kind.yaml` / `cust_err_kind.gen.go`.
 * Primary discriminator for client handling (HTTP status is derived from kind on server).
 * Update when backend errorgen catalogs change.
 */
enum class ApiErrorKind(val wire: String, val defaultHttpStatus: Int) {
    Other("ERR_KIND_OTHER", 500),
    Invalid("ERR_KIND_INVALID", 400),
    Io("ERR_KIND_IO", 500),
    Exist("ERR_KIND_EXIST", 422),
    NotExist("ERR_KIND_NOT_EXIST", 404),
    Private("ERR_KIND_PRIVATE", 500),
    Internal("ERR_KIND_INTERNAL", 500),
    BrokenLink("ERR_KIND_BROKEN_LINK", 500),
    Database("ERR_KIND_DATABASE", 500),
    Validation("ERR_KIND_VALIDATION", 400),
    Unanticipated("ERR_KIND_UNANTICIPATED", 500),
    InvalidRequest("ERR_KIND_INVALID_REQUEST", 400),
    NotActive("ERR_KIND_NOT_ACTIVE", 422),
    Unauthorized("ERR_KIND_UNAUTHORIZED", 401),
    Forbidden("ERR_KIND_FORBIDDEN", 403),
    AuthFailed("ERR_KIND_AUTH_FAILED", 401),
    ServiceUnavailable("ERR_KIND_SERVICE_UNAVAILABLE", 503),
    Timeout("ERR_KIND_TIMEOUT", 504),
    ;

    companion object {
        fun fromWire(value: String?): ApiErrorKind? {
            if (value.isNullOrBlank()) return null
            val normalized = value.trim().uppercase().replace('-', '_')
            return entries.firstOrNull { it.wire.equals(normalized, ignoreCase = true) }
                ?: entries.firstOrNull {
                    it.wire.removePrefix("ERR_KIND_").equals(
                        normalized.removePrefix("ERR_KIND_"),
                        ignoreCase = true,
                    )
                }
        }
    }
}

/**
 * Mirror of backend `config/errors/err_code_*.yaml` / `cust_err_code.gen.go`.
 * Secondary discriminator — many 401/403 responses still use [DefInternal].
 */
enum class ApiErrorCode(val wire: String) {
    JsonMarshal("ERR_CODE_JSON_MARSHAL"),
    ResourceNotFound("ERR_CODE_RESOURCE_NOT_FOUND"),
    DefInternal("ERR_CODE_DEF_INTERNAL"),
    InvalidTrace("ERR_CODE_INVALID_TRACE"),
    IncompatibleType("ERR_CODE_INCOMPATIBLE_TYPE"),
    ReqBodyRead("ERR_CODE_REQ_BODY_READ"),
    DecodeString("ERR_CODE_DECODE_STRING"),
    EmptyReq("ERR_CODE_EMPTY_REQ"),
    InvalidReq("ERR_CODE_INVALID_REQ"),
    InvalidCredentials("ERR_CODE_INVALID_CREDENTIALS"),
    EncryptBody("ERR_CODE_ENCRYPT_BODY"),
    DecryptBody("ERR_CODE_DECRYPT_BODY"),
    MapParse("ERR_CODE_MAP_PARSE"),
    CreatePublicKey("ERR_CODE_CREATE_PUBLIC_KEY"),
    CreatePrivateKey("ERR_CODE_CREATE_PRIVATE_KEY"),
    PgConnect("ERR_CODE_PG_CONNECT"),
    PgQuery("ERR_CODE_PG_QUERY"),
    RedisGet("ERR_CODE_REDIS_GET"),
    RedisSet("ERR_CODE_REDIS_SET"),
    RustfsNotFound("ERR_CODE_RUSTFS_NOT_FOUND"),
    RustfsUpload("ERR_CODE_RUSTFS_UPLOAD"),
    ;

    companion object {
        fun fromWire(value: String?): ApiErrorCode? {
            if (value.isNullOrBlank()) return null
            val normalized = value.trim().uppercase().replace('-', '_')
            return entries.firstOrNull { it.wire.equals(normalized, ignoreCase = true) }
                ?: entries.firstOrNull {
                    it.wire.removePrefix("ERR_CODE_").equals(
                        normalized.removePrefix("ERR_CODE_"),
                        ignoreCase = true,
                    )
                }
        }
    }
}
