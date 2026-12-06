package es.pedrazamiguez.splittrip.features.settings.presentation.mapper.impl

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.domain.constant.BillingConstants
import es.pedrazamiguez.splittrip.domain.enums.AiEngineType
import es.pedrazamiguez.splittrip.domain.enums.BillingInterval
import es.pedrazamiguez.splittrip.domain.enums.SubscriptionTier
import es.pedrazamiguez.splittrip.domain.model.DeviceCompatibilityResult
import es.pedrazamiguez.splittrip.domain.model.ExtractionCapability
import es.pedrazamiguez.splittrip.domain.model.LocalAiModelPackState
import es.pedrazamiguez.splittrip.domain.model.ModelPackCatalogEntry
import es.pedrazamiguez.splittrip.domain.model.ModelPackConfig
import es.pedrazamiguez.splittrip.domain.model.ModelPackIncompatibilityReason
import es.pedrazamiguez.splittrip.domain.model.ModelPackStatus
import es.pedrazamiguez.splittrip.domain.model.ModelPackTier
import es.pedrazamiguez.splittrip.domain.model.SubscriptionProduct
import es.pedrazamiguez.splittrip.features.settings.R
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SubscriptionFeatureStatus
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SubscriptionFeatureUiModel
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SubscriptionPlanUiModel
import io.mockk.every
import io.mockk.mockk
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("SubscriptionsUiMapperImpl")
class SubscriptionsUiMapperImplTest {

    private lateinit var localeProvider: LocaleProvider
    private lateinit var mapper: SubscriptionsUiMapperImpl

    @BeforeEach
    fun setUp() {
        localeProvider = mockk()
        every { localeProvider.getCurrentLocale() } returns Locale.ENGLISH
        mapper = SubscriptionsUiMapperImpl(localeProvider = localeProvider)
    }

    private fun assertFeature(
        feature: SubscriptionFeatureUiModel,
        expectedResId: Int,
        expectedStatus: SubscriptionFeatureStatus,
        expectedHighlighted: Boolean = false
    ) {
        val labelRes = assertInstanceOf(UiText.StringResource::class.java, feature.label)
        assertEquals(expectedResId, labelRes.resId)
        assertEquals(expectedStatus, feature.status)
        assertEquals(expectedStatus == SubscriptionFeatureStatus.INCLUDED, feature.isIncluded)
        assertEquals(expectedHighlighted, feature.isHighlighted)
    }

    private fun assertFreePlan(freePlan: SubscriptionPlanUiModel) {
        assertEquals(SubscriptionTier.FREE, freePlan.tier)
        val freeTitle = assertInstanceOf(UiText.StringResource::class.java, freePlan.title)
        assertEquals(R.string.subscriptions_tier_free_title, freeTitle.resId)
        val freePrice = assertInstanceOf(UiText.StringResource::class.java, freePlan.price)
        assertEquals(R.string.subscriptions_tier_free_price, freePrice.resId)
        val freePeriod = assertInstanceOf(UiText.StringResource::class.java, freePlan.period)
        assertEquals(R.string.subscriptions_tier_free_period, freePeriod.resId)
        assertNull(freePlan.badge)
        assertNull(freePlan.billingDetail)
        assertNull(freePlan.compatibilityNotice)
        assertTrue(freePlan.isCurrentPlan)
        assertFalse(freePlan.isCtaButtonEnabled)
        assertFalse(freePlan.isHighlightedCard)
        assertEquals(8, freePlan.features.size)
        assertFeature(
            freePlan.features[0],
            R.string.subscriptions_feature_free_groups,
            expectedStatus = SubscriptionFeatureStatus.INCLUDED
        )
        assertFeature(
            freePlan.features[1],
            R.string.subscriptions_feature_free_members,
            expectedStatus = SubscriptionFeatureStatus.INCLUDED
        )
        assertFeature(
            freePlan.features[2],
            R.string.subscriptions_feature_free_standard_calc,
            expectedStatus = SubscriptionFeatureStatus.INCLUDED
        )
        assertFeature(
            freePlan.features[3],
            R.string.subscriptions_feature_free_multi_currency,
            expectedStatus = SubscriptionFeatureStatus.INCLUDED
        )
        assertFeature(
            freePlan.features[4],
            R.string.subscriptions_feature_subunits,
            expectedStatus = SubscriptionFeatureStatus.EXCLUDED
        )
        assertFeature(
            freePlan.features[5],
            R.string.subscriptions_feature_pro_ai_ocr,
            expectedStatus = SubscriptionFeatureStatus.EXCLUDED
        )
        assertFeature(
            freePlan.features[6],
            R.string.subscriptions_feature_pro_report_exports,
            expectedStatus = SubscriptionFeatureStatus.EXCLUDED
        )
        assertFeature(
            freePlan.features[7],
            R.string.subscriptions_feature_pro_ad_free,
            expectedStatus = SubscriptionFeatureStatus.EXCLUDED
        )
    }

    private fun assertProPlan(
        proPlan: SubscriptionPlanUiModel,
        expectedCtaEnabled: Boolean = false
    ) {
        assertEquals(SubscriptionTier.PRO, proPlan.tier)
        val proTitle = assertInstanceOf(UiText.StringResource::class.java, proPlan.title)
        assertEquals(R.string.subscriptions_tier_pro_title, proTitle.resId)
        val proPrice = assertInstanceOf(UiText.StringResource::class.java, proPlan.price)
        assertEquals(R.string.subscriptions_tier_pro_price_annual, proPrice.resId)
        val proPeriod = assertInstanceOf(UiText.StringResource::class.java, proPlan.period)
        assertEquals(R.string.subscriptions_period_month, proPeriod.resId)
        val billingDetail = assertInstanceOf(UiText.StringResource::class.java, proPlan.billingDetail)
        assertEquals(R.string.subscriptions_tier_pro_billing_annual_detail, billingDetail.resId)
        assertEquals(1, billingDetail.args.size)
        val detailArg = assertInstanceOf(UiText.StringResource::class.java, billingDetail.args[0])
        assertEquals(R.string.subscriptions_tier_pro_price_annual_total, detailArg.resId)
        val proBadge = assertInstanceOf(UiText.StringResource::class.java, proPlan.badge)
        assertEquals(R.string.subscriptions_badge_popular, proBadge.resId)
        assertNull(proPlan.compatibilityNotice)
        assertFalse(proPlan.isCurrentPlan)
        assertEquals(expectedCtaEnabled, proPlan.isCtaButtonEnabled)
        assertTrue(proPlan.isHighlightedCard)
        assertProPlanFeatures(proPlan.features)
    }

    private fun assertProPlanFeatures(features: List<SubscriptionFeatureUiModel>) {
        assertEquals(6, features.size)
        assertFeature(
            features[0],
            R.string.subscriptions_feature_pro_unlimited_groups,
            expectedStatus = SubscriptionFeatureStatus.INCLUDED,
            expectedHighlighted = true
        )
        assertFeature(
            features[1],
            R.string.subscriptions_feature_pro_members,
            expectedStatus = SubscriptionFeatureStatus.INCLUDED,
            expectedHighlighted = true
        )
        assertFeature(
            features[2],
            R.string.subscriptions_feature_subunits,
            expectedStatus = SubscriptionFeatureStatus.INCLUDED,
            expectedHighlighted = true
        )
        assertFeature(
            features[3],
            R.string.subscriptions_feature_pro_ai_ocr,
            expectedStatus = SubscriptionFeatureStatus.INCLUDED,
            expectedHighlighted = true
        )
        assertFeature(
            features[4],
            R.string.subscriptions_feature_pro_report_exports,
            expectedStatus = SubscriptionFeatureStatus.INCLUDED,
            expectedHighlighted = true
        )
        assertFeature(
            features[5],
            R.string.subscriptions_feature_pro_ad_free,
            expectedStatus = SubscriptionFeatureStatus.INCLUDED,
            expectedHighlighted = true
        )
    }

    @Nested
    @DisplayName("mapPlans")
    inner class MapPlans {

        @Test
        fun `mapPlans generates Free and Pro plans with Annual pricing when Annual selected`() {
            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.ANNUAL,
                products = emptyList(),
                extractionCapability = ExtractionCapability.ON_DEVICE_AI
            )

            assertEquals(2, plans.size)
            assertFreePlan(plans[0])
            assertProPlan(plans[1])
        }

        @Test
        fun `mapPlans generates Pro plan with Monthly pricing when Monthly selected`() {
            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.MONTHLY,
                products = emptyList(),
                extractionCapability = ExtractionCapability.ON_DEVICE_AI
            )

            val proPlan = plans.first { it.tier == SubscriptionTier.PRO }
            val proPrice = assertInstanceOf(UiText.StringResource::class.java, proPlan.price)
            assertEquals(R.string.subscriptions_tier_pro_price_monthly, proPrice.resId)
            val proPeriod = assertInstanceOf(UiText.StringResource::class.java, proPlan.period)
            assertEquals(R.string.subscriptions_period_month, proPeriod.resId)
        }

        @Test
        @DisplayName("formats monthly headline price dynamically with formattedPrice and null billingDetail")
        fun `mapPlans with SubscriptionProducts formats monthly headline price`() {
            val monthlyProduct = SubscriptionProduct(
                productId = BillingConstants.PRODUCT_ID_PRO_MONTHLY,
                tier = SubscriptionTier.PRO,
                billingInterval = BillingInterval.MONTHLY,
                formattedPrice = "$4.99",
                priceAmountMicros = 4990000L,
                priceCurrencyCode = "USD"
            )

            val monthlyPlans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.MONTHLY,
                products = listOf(monthlyProduct),
                extractionCapability = ExtractionCapability.ON_DEVICE_AI
            )
            val monthlyPro = monthlyPlans.first { it.tier == SubscriptionTier.PRO }
            val dynamicMonthlyPrice = assertInstanceOf(UiText.DynamicString::class.java, monthlyPro.price)
            assertEquals("$4.99", dynamicMonthlyPrice.value)
            assertNull(monthlyPro.billingDetail)
        }

        @Test
        @DisplayName("formats annual headline price as monthly equivalent and billing detail as full annual price")
        fun `mapPlans with SubscriptionProducts formats annual headline price`() {
            every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
            val annualProduct = SubscriptionProduct(
                productId = BillingConstants.PRODUCT_ID_PRO_ANNUAL,
                tier = SubscriptionTier.PRO,
                billingInterval = BillingInterval.ANNUAL,
                formattedPrice = "26,99 €",
                priceAmountMicros = 26990000L,
                priceCurrencyCode = "EUR"
            )

            val annualPlans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.ANNUAL,
                products = listOf(annualProduct),
                extractionCapability = ExtractionCapability.ON_DEVICE_AI
            )
            val annualPro = annualPlans.first { it.tier == SubscriptionTier.PRO }
            val dynamicAnnualPrice = assertInstanceOf(UiText.DynamicString::class.java, annualPro.price)
            assertEquals("2,25\u00A0€", dynamicAnnualPrice.value)
            val proPeriod = assertInstanceOf(UiText.StringResource::class.java, annualPro.period)
            assertEquals(R.string.subscriptions_period_month, proPeriod.resId)
            val billingDetail = assertInstanceOf(UiText.StringResource::class.java, annualPro.billingDetail)
            assertEquals(R.string.subscriptions_tier_pro_billing_annual_detail, billingDetail.resId)
            assertEquals(1, billingDetail.args.size)
            assertEquals("26,99 €", billingDetail.args[0])
        }

        @Test
        fun `mapPlans Pro with Monthly interval has null billingDetail`() {
            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.MONTHLY,
                products = emptyList(),
                extractionCapability = ExtractionCapability.ON_DEVICE_AI
            )
            val proPlan = plans.first { it.tier == SubscriptionTier.PRO }
            assertNull(proPlan.billingDetail)
            val proPeriod = assertInstanceOf(UiText.StringResource::class.java, proPlan.period)
            assertEquals(R.string.subscriptions_period_month, proPeriod.resId)
        }

        @Test
        fun `mapPlans sets Pro as current plan when user tier is Pro`() {
            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.PRO,
                selectedInterval = BillingInterval.ANNUAL,
                products = emptyList(),
                extractionCapability = ExtractionCapability.ON_DEVICE_AI
            )

            val freePlan = plans.first { it.tier == SubscriptionTier.FREE }
            val proPlan = plans.first { it.tier == SubscriptionTier.PRO }

            assertFalse(freePlan.isCurrentPlan)
            assertTrue(freePlan.isCtaButtonEnabled)
            val freeCtaText = assertInstanceOf(UiText.StringResource::class.java, freePlan.ctaButtonText)
            assertEquals(R.string.subscriptions_cta_manage_subscription, freeCtaText.resId)

            assertTrue(proPlan.isCurrentPlan)
            assertFalse(proPlan.isCtaButtonEnabled)
            val ctaText = assertInstanceOf(UiText.StringResource::class.java, proPlan.ctaButtonText)
            assertEquals(R.string.subscriptions_cta_current_plan, ctaText.resId)
        }
    }

    @Nested
    @DisplayName("formatSavingsBadge")
    inner class FormatSavingsBadge {

        @Test
        fun `formatSavingsBadge returns annual save badge resource`() {
            val result = mapper.formatSavingsBadge()
            val res = assertInstanceOf(UiText.StringResource::class.java, result)
            assertEquals(R.string.subscriptions_annual_save_badge, res.resId)
        }
    }

    @Nested
    @DisplayName("formatUpgradeSuccessMessage")
    inner class FormatUpgradeSuccessMessage {

        @Test
        fun `formatUpgradeSuccessMessage for PRO returns upgrade success message with PRO title`() {
            val result = mapper.formatUpgradeSuccessMessage(SubscriptionTier.PRO)
            val res = assertInstanceOf(UiText.StringResource::class.java, result)
            assertEquals(R.string.subscriptions_upgrade_success, res.resId)
            assertEquals(1, res.args.size)
            val innerRes = assertInstanceOf(UiText.StringResource::class.java, res.args[0])
            assertEquals(R.string.subscriptions_tier_pro_title, innerRes.resId)
        }

        @Test
        fun `formatUpgradeSuccessMessage for FREE returns upgrade success message with FREE title`() {
            val result = mapper.formatUpgradeSuccessMessage(SubscriptionTier.FREE)
            val res = assertInstanceOf(UiText.StringResource::class.java, result)
            assertEquals(R.string.subscriptions_upgrade_success, res.resId)
            assertEquals(1, res.args.size)
            val innerRes = assertInstanceOf(UiText.StringResource::class.java, res.args[0])
            assertEquals(R.string.subscriptions_tier_free_title, innerRes.resId)
        }
    }

    @Nested
    @DisplayName("formatRestorePurchasesSuccessMessage")
    inner class FormatRestorePurchasesSuccessMessage {

        @Test
        fun `formatRestorePurchasesSuccessMessage returns restore success message`() {
            val result = mapper.formatRestorePurchasesSuccessMessage()
            val res = assertInstanceOf(UiText.StringResource::class.java, result)
            assertEquals(R.string.subscriptions_restore_success, res.resId)
        }
    }

    @Nested
    @DisplayName("Play Billing formatters")
    inner class PlayBillingFormatters {

        @Test
        fun `formatPurchasePendingMessage returns correct string resource`() {
            val result = mapper.formatPurchasePendingMessage()
            val res = assertInstanceOf(UiText.StringResource::class.java, result)
            assertEquals(R.string.subscriptions_purchase_pending, res.resId)
        }

        @Test
        fun `formatAlreadyOwnedMessage returns correct string resource`() {
            val result = mapper.formatAlreadyOwnedMessage()
            val res = assertInstanceOf(UiText.StringResource::class.java, result)
            assertEquals(R.string.subscriptions_purchase_already_owned, res.resId)
        }

        @Test
        fun `formatNoPurchasesToRestoreMessage returns correct string resource`() {
            val result = mapper.formatNoPurchasesToRestoreMessage()
            val res = assertInstanceOf(UiText.StringResource::class.java, result)
            assertEquals(R.string.subscriptions_restore_none_found, res.resId)
        }

        @Test
        fun `mapPlans disables Pro CTA button when product is not available in products list`() {
            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.ANNUAL,
                products = emptyList(),
                extractionCapability = ExtractionCapability.ON_DEVICE_AI
            )
            val proPlan = plans.first { it.tier == SubscriptionTier.PRO }
            assertFalse(proPlan.isCtaButtonEnabled)
        }

        @Test
        fun `mapPlans enables Pro CTA button when product is available in products list`() {
            val annualProduct = SubscriptionProduct(
                productId = BillingConstants.PRODUCT_ID_PRO_ANNUAL,
                tier = SubscriptionTier.PRO,
                billingInterval = BillingInterval.ANNUAL,
                formattedPrice = "$39.99",
                priceAmountMicros = 39990000L,
                priceCurrencyCode = "USD"
            )
            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.ANNUAL,
                products = listOf(annualProduct),
                extractionCapability = ExtractionCapability.ON_DEVICE_AI
            )
            val proPlan = plans.first { it.tier == SubscriptionTier.PRO }
            assertTrue(proPlan.isCtaButtonEnabled)
        }

        @Test
        fun `formatBillingError returns sanitized error message string resource`() {
            val result = mapper.formatBillingError()
            val res = assertInstanceOf(UiText.StringResource::class.java, result)
            assertEquals(R.string.subscriptions_billing_error, res.resId)
            assertTrue(res.args.isEmpty())
        }

        @Test
        fun `formatSubscriptionsUnavailableMessage returns service unavailable string resource`() {
            val result = mapper.formatSubscriptionsUnavailableMessage()
            val res = assertInstanceOf(UiText.StringResource::class.java, result)
            assertEquals(R.string.subscriptions_service_unavailable, res.resId)
            assertTrue(res.args.isEmpty())
        }

        @Test
        fun `formatComplimentaryProMessage returns complimentary pro info string resource`() {
            val result = mapper.formatComplimentaryProMessage()
            val res = assertInstanceOf(UiText.StringResource::class.java, result)
            assertEquals(R.string.subscriptions_complimentary_pro_manage_info, res.resId)
            assertTrue(res.args.isEmpty())
        }
    }

    @Nested
    @DisplayName("UnsupportedDevice")
    inner class UnsupportedDevice {

        @Test
        fun `mapPlans on UNSUPPORTED device adapts Pro description, AI feature, and compatibilityNotice`() {
            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.ANNUAL,
                products = emptyList(),
                extractionCapability = ExtractionCapability.UNSUPPORTED
            )

            val proPlan = plans.first { it.tier == SubscriptionTier.PRO }
            val descriptionRes = assertInstanceOf(UiText.StringResource::class.java, proPlan.description)
            assertEquals(R.string.subscriptions_tier_pro_description_no_ai, descriptionRes.resId)

            val noticeRes = assertInstanceOf(UiText.StringResource::class.java, proPlan.compatibilityNotice)
            assertEquals(R.string.subscriptions_ai_unsupported_device_notice, noticeRes.resId)

            assertEquals(6, proPlan.features.size)
            assertFeature(
                proPlan.features[0],
                R.string.subscriptions_feature_pro_unlimited_groups,
                expectedStatus = SubscriptionFeatureStatus.INCLUDED,
                expectedHighlighted = true
            )
            assertFeature(
                proPlan.features[1],
                R.string.subscriptions_feature_pro_members,
                expectedStatus = SubscriptionFeatureStatus.INCLUDED,
                expectedHighlighted = true
            )
            assertFeature(
                proPlan.features[2],
                R.string.subscriptions_feature_subunits,
                expectedStatus = SubscriptionFeatureStatus.INCLUDED,
                expectedHighlighted = true
            )
            assertFeature(
                proPlan.features[3],
                R.string.subscriptions_feature_pro_report_exports,
                expectedStatus = SubscriptionFeatureStatus.INCLUDED,
                expectedHighlighted = true
            )
            assertFeature(
                proPlan.features[4],
                R.string.subscriptions_feature_pro_ad_free,
                expectedStatus = SubscriptionFeatureStatus.INCLUDED,
                expectedHighlighted = true
            )
            assertFeature(
                proPlan.features[5],
                R.string.subscriptions_feature_pro_ai_ocr_unsupported,
                expectedStatus = SubscriptionFeatureStatus.UNAVAILABLE_ON_DEVICE,
                expectedHighlighted = false
            )
        }

        @Test
        fun `mapPlans on UNSUPPORTED device omits AI receipt scanning from Free plan excluded features`() {
            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.ANNUAL,
                products = emptyList(),
                extractionCapability = ExtractionCapability.UNSUPPORTED
            )

            val freePlan = plans.first { it.tier == SubscriptionTier.FREE }
            assertNull(freePlan.compatibilityNotice)
            assertEquals(7, freePlan.features.size)
            val featureResIds = freePlan.features.map {
                assertInstanceOf(UiText.StringResource::class.java, it.label).resId
            }
            assertFalse(featureResIds.contains(R.string.subscriptions_feature_pro_ai_ocr))
        }

        @Test
        fun `mapPlans on UNSUPPORTED device keeps adapted Pro copy and compatibilityNotice when user is already PRO`() {
            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.PRO,
                selectedInterval = BillingInterval.MONTHLY,
                products = emptyList(),
                extractionCapability = ExtractionCapability.UNSUPPORTED
            )

            val proPlan = plans.first { it.tier == SubscriptionTier.PRO }
            assertTrue(proPlan.isCurrentPlan)
            val descriptionRes = assertInstanceOf(UiText.StringResource::class.java, proPlan.description)
            assertEquals(R.string.subscriptions_tier_pro_description_no_ai, descriptionRes.resId)
            val noticeRes = assertInstanceOf(UiText.StringResource::class.java, proPlan.compatibilityNotice)
            assertEquals(R.string.subscriptions_ai_unsupported_device_notice, noticeRes.resId)
            assertEquals(SubscriptionFeatureStatus.UNAVAILABLE_ON_DEVICE, proPlan.features[5].status)
        }
    }

    @Nested
    @DisplayName("LocalAiPackCompatibility")
    inner class LocalAiPackCompatibility {

        private val compatibleResult = DeviceCompatibilityResult(
            isCompatible = true,
            reason = null,
            availableRamMb = 6144L,
            requiredRamMb = 2048,
            availableStorageBytes = 4_000_000_000L,
            requiredStorageBytes = 1_073_741_824L,
            supportedAbis = listOf("arm64-v8a")
        )

        private fun catalogEntry(isCompatible: Boolean): ModelPackCatalogEntry = ModelPackCatalogEntry(
            config = ModelPackConfig(
                packId = "qwen3-0.6b-litert-v1",
                displayName = "Compact",
                tier = ModelPackTier.COMPACT,
                priority = 10,
                version = "1.0.0",
                downloadUrl = "https://models.splittrip.eu/compact.litertlm",
                sha256Checksum = "a".repeat(64),
                sizeBytes = 343_490_560L,
                minRamMb = 2048,
                minFreeStorageBytes = 1_073_741_824L,
                isEnabled = true
            ),
            compatibility = compatibleResult.copy(
                isCompatible = isCompatible,
                reason = if (isCompatible) null else ModelPackIncompatibilityReason.INSUFFICIENT_RAM
            ),
            status = if (isCompatible) {
                ModelPackStatus.NotInstalled("1.0.0", 343_490_560L, "qwen3-0.6b-litert-v1")
            } else {
                ModelPackStatus.Incompatible(
                    reason = ModelPackIncompatibilityReason.INSUFFICIENT_RAM,
                    requiredRamMb = 2048,
                    availableRamMb = 1024L,
                    requiredStorageBytes = 1_073_741_824L,
                    availableStorageBytes = 4_000_000_000L,
                    packId = "qwen3-0.6b-litert-v1"
                )
            },
            isRecommended = isCompatible,
            isInstalled = false,
            isActiveDownload = false
        )

        @Test
        fun `mapPlans treats non-AICore device with compatible LiteRT-LM catalog pack as AI-supported`() {
            val packState = LocalAiModelPackState(
                status = ModelPackStatus.NotInstalled("1.0.0", 343_490_560L),
                compatibility = compatibleResult,
                isEntitled = true,
                isWifiOnly = true,
                isAiCoreSupported = false,
                activeEngine = AiEngineType.AI_CORE_GEMMA_4,
                catalogEntries = listOf(catalogEntry(isCompatible = true))
            )

            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.ANNUAL,
                products = emptyList(),
                extractionCapability = ExtractionCapability.UNSUPPORTED,
                localAiModelPackState = packState
            )

            val freePlan = plans.first { it.tier == SubscriptionTier.FREE }
            val proPlan = plans.first { it.tier == SubscriptionTier.PRO }

            val descriptionRes = assertInstanceOf(UiText.StringResource::class.java, proPlan.description)
            assertEquals(R.string.subscriptions_tier_pro_description, descriptionRes.resId)
            assertNull(proPlan.compatibilityNotice)
            assertFeature(
                proPlan.features[3],
                R.string.subscriptions_feature_pro_ai_ocr,
                expectedStatus = SubscriptionFeatureStatus.INCLUDED,
                expectedHighlighted = true
            )
            assertFeature(
                freePlan.features[5],
                R.string.subscriptions_feature_pro_ai_ocr,
                expectedStatus = SubscriptionFeatureStatus.EXCLUDED,
                expectedHighlighted = false
            )
        }

        @Test
        fun `mapPlans treats non-AICore device with no compatible LiteRT-LM catalog pack as UNAVAILABLE_ON_DEVICE`() {
            val incompatibleResult = compatibleResult.copy(
                isCompatible = false,
                reason = ModelPackIncompatibilityReason.INSUFFICIENT_RAM
            )
            val packState = LocalAiModelPackState(
                status = ModelPackStatus.Incompatible(
                    reason = ModelPackIncompatibilityReason.INSUFFICIENT_RAM,
                    requiredRamMb = 2048,
                    availableRamMb = 1024L,
                    requiredStorageBytes = 1_073_741_824L,
                    availableStorageBytes = 4_000_000_000L
                ),
                compatibility = incompatibleResult,
                isEntitled = true,
                isWifiOnly = true,
                isAiCoreSupported = false,
                activeEngine = AiEngineType.AI_CORE_GEMMA_4,
                catalogEntries = listOf(catalogEntry(isCompatible = false))
            )

            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.ANNUAL,
                products = emptyList(),
                extractionCapability = ExtractionCapability.UNSUPPORTED,
                localAiModelPackState = packState
            )

            val freePlan = plans.first { it.tier == SubscriptionTier.FREE }
            val proPlan = plans.first { it.tier == SubscriptionTier.PRO }

            val descriptionRes = assertInstanceOf(UiText.StringResource::class.java, proPlan.description)
            assertEquals(R.string.subscriptions_tier_pro_description_no_ai, descriptionRes.resId)
            val noticeRes = assertInstanceOf(UiText.StringResource::class.java, proPlan.compatibilityNotice)
            assertEquals(R.string.subscriptions_ai_unsupported_device_notice, noticeRes.resId)
            assertFeature(
                proPlan.features[5],
                R.string.subscriptions_feature_pro_ai_ocr_unsupported,
                expectedStatus = SubscriptionFeatureStatus.UNAVAILABLE_ON_DEVICE,
                expectedHighlighted = false
            )
            val freeFeatureResIds = freePlan.features.map {
                assertInstanceOf(UiText.StringResource::class.java, it.label).resId
            }
            assertFalse(freeFeatureResIds.contains(R.string.subscriptions_feature_pro_ai_ocr))
        }

        @Test
        fun `mapPlans treats device with isAiCoreSupported true in packState as AI-supported`() {
            val incompatibleResult = compatibleResult.copy(
                isCompatible = false,
                reason = ModelPackIncompatibilityReason.INSUFFICIENT_RAM
            )
            val packState = LocalAiModelPackState(
                status = ModelPackStatus.NotInstalled("1.0.0", 343_490_560L),
                compatibility = incompatibleResult,
                isEntitled = true,
                isWifiOnly = true,
                isAiCoreSupported = true,
                activeEngine = AiEngineType.AI_CORE_GEMMA_4,
                catalogEntries = listOf(catalogEntry(isCompatible = false))
            )

            val plans = mapper.mapPlans(
                currentTier = SubscriptionTier.FREE,
                selectedInterval = BillingInterval.ANNUAL,
                products = emptyList(),
                extractionCapability = ExtractionCapability.UNSUPPORTED,
                localAiModelPackState = packState
            )

            val proPlan = plans.first { it.tier == SubscriptionTier.PRO }
            assertFeature(
                proPlan.features[3],
                R.string.subscriptions_feature_pro_ai_ocr,
                expectedStatus = SubscriptionFeatureStatus.INCLUDED,
                expectedHighlighted = true
            )
        }
    }
}
