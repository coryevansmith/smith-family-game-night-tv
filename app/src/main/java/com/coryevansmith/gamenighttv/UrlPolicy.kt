package com.coryevansmith.gamenighttv

import java.net.URI
import java.net.URISyntaxException

object UrlPolicy {
    const val HOME_URL = "https://coryevansmith.github.io/family-christmas-jeopardy/"
    const val ALLOWED_HOST = "coryevansmith.github.io"

    sealed interface Action {
        data object AllowInApp : Action
        data object OpenExternal : Action
        data object Block : Action
    }

    fun decide(urlString: String?, allowedHost: String = ALLOWED_HOST): Action {
        if (urlString.isNullOrBlank()) return Action.Block
        val uri = try {
            URI(urlString)
        } catch (_: URISyntaxException) {
            return Action.Block
        }
        val scheme = uri.scheme?.lowercase() ?: return Action.Block
        if (scheme != "http" && scheme != "https") {
            return Action.Block
        }
        val host = uri.host?.lowercase() ?: return Action.Block
        return if (host == allowedHost || host.endsWith(".$allowedHost")) {
            Action.AllowInApp
        } else {
            Action.OpenExternal
        }
    }

    fun isHubRoot(urlString: String?): Boolean {
        if (urlString.isNullOrBlank()) return true
        val uri = try {
            URI(urlString)
        } catch (_: URISyntaxException) {
            return false
        }
        val path = uri.path?.trimEnd('/') ?: ""
        val isRootPath = path == "/family-christmas-jeopardy" ||
            path == "/family-christmas-jeopardy/index.html" ||
            path == "/family-christmas-jeopardy/test" ||
            path == "/family-christmas-jeopardy/test/index.html"
        return isRootPath && uri.fragment.isNullOrEmpty() && uri.query.isNullOrEmpty()
    }
}
