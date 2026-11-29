package jp.glory.practice.agentic.shared.spring

import org.springframework.stereotype.Component

@Component
class TraceIdValidator {
    fun isValid(traceId: String): Boolean = traceId.length == 36 && UUID_PATTERN.matches(traceId)

    companion object {
        private val UUID_PATTERN =
            Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
    }
}
