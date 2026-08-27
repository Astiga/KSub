package fm.ksub.network

/**
 * Values of these Subsonic query parameters must never leave the process:
 *  - `p` is the password, sent as `enc:<hex>`, which is plaintext in hexadecimal, not encryption
 *  - `t`/`s` are the token and salt of the hashed scheme, should the app ever adopt it
 *
 * `u` (username) is deliberately kept — it is not a credential and support needs it.
 */
private val credentialParamRegex = Regex("([?&](?:p|t|s)=)[^&\\s\"')\\]]*", RegexOption.IGNORE_CASE)

/**
 * Replaces every credential-bearing query-parameter value in this string with `REDACTED`.
 *
 * Ktor puts the full request URL in the `message` of `ResponseException` and
 * `HttpRequestTimeoutException`, so an exception message from [fm.ksub.utils.BaseApi] carries the
 * user's password. Apply this to any such message before logging it or showing it to the user.
 * Redacting rather than dropping keeps it obvious to a reader that a value was removed.
 */
fun String.redactCredentials(): String = credentialParamRegex.replace(this, "$1REDACTED")

/**
 * The safe form of an exception's message: never null, never carrying credentials.
 *
 * Ktor puts the full request URL — including `p=enc:<hex>`, the user's plaintext password in
 * hexadecimal — in the `message` of `ResponseException` and `HttpRequestTimeoutException`, and
 * [fm.ksub.utils.BaseApi] sets `expectSuccess = true`, so any non-2xx produces one. Read exception
 * text through this and never through `.message` directly.
 *
 * Callers that need to distinguish "no message" from "empty message" — to fall back to a localised
 * string — should null-check `message` themselves and call [redactCredentials] on the result.
 */
fun Throwable.safeMessage(): String = message.orEmpty().redactCredentials()
