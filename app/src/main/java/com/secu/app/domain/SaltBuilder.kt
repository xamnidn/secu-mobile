package com.secu.app.domain

import com.secu.app.data.ServiceNormalizer

object SaltBuilder {

    const val PROFILE_V2 = "argon2id\$v=19\$m=65536,t=3,p=4"

    fun build(serviceName: String, deviceComponent: String = "", rotationVersion: Int = 1): String {
        val normalizedService = ServiceNormalizer.normalize(serviceName)
        require(normalizedService.isNotEmpty()) { "Service name must not be blank" }
        require(rotationVersion in 1..999) { "Rotation version must be between 1 and 999" }
        return "$PROFILE_V2:$deviceComponent:$normalizedService:$rotationVersion"
    }
}
