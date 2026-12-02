package es.pedrazamiguez.splittrip.features.settlement.presentation.component

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element

class YourBalanceStringsTest {

    @Test
    fun `your_balance_label_pocket_balance matches balances_member_pocket_balance in EN, ES, and ES-rAN`() {
        val expectedByLocale = listOf(
            "values" to "In pocket",
            "values-es" to "En el pocket",
            "values-es-rAN" to "En er pockêh"
        )

        expectedByLocale.forEach { (qualifier, expected) ->
            val settlementsStrings = loadStrings("src/main/res/$qualifier/strings.xml")
            val balancesStrings = loadStrings("../balances/src/main/res/$qualifier/strings.xml")

            val yourBalanceValue = settlementsStrings["your_balance_label_pocket_balance"]
            val balancesValue = balancesStrings["balances_member_pocket_balance"]

            assertEquals(expected, yourBalanceValue, "Unexpected your_balance_label_pocket_balance in $qualifier")
            assertEquals(balancesValue, yourBalanceValue, "Pocket balance copy mismatch in $qualifier")
        }
    }

    @Test
    fun `your_balance Spanish strings do not use legacy cuenta terminology for pocket`() {
        val esStrings = loadStrings("src/main/res/values-es/strings.xml")
        val yourBalanceEntries = esStrings.filterKeys { it.startsWith("your_balance_") }

        assertTrue(yourBalanceEntries.isNotEmpty(), "Expected your_balance_* entries in values-es/strings.xml")
        yourBalanceEntries.forEach { (key, value) ->
            assertFalse(
                value.contains("cuenta", ignoreCase = true),
                "ES '$key' must not use legacy 'cuenta' terminology: $value"
            )
        }
    }

    private fun loadStrings(relativePath: String): Map<String, String> {
        val file = resolveResFile(relativePath)
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        val result = mutableMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val element = nodes.item(i) as Element
            result[element.getAttribute("name")] = element.textContent
        }
        return result
    }

    private fun resolveResFile(relativePath: String): File {
        val moduleRelative = File(relativePath)
        if (moduleRelative.exists()) return moduleRelative

        val rootRelative = if (relativePath.startsWith("../balances/")) {
            File("features/balances/${relativePath.removePrefix("../balances/")}")
        } else {
            File("features/settlements/$relativePath")
        }
        check(rootRelative.exists()) { "Could not locate resource file: $relativePath" }
        return rootRelative
    }
}
