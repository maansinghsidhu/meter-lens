package io.appfactory.meterlens.platform

/**
 * Strict tenant boundary identifier for MeterLens inside shared Firebase project `fleet-01-maani`.
 * Never share collections, configs, or local storage with sibling tenants.
 */
object TenantConfig {
    const val APP_TENANT_ID: String = "meter-lens"
    const val SCHEMA_VERSION: Int = 1
}
