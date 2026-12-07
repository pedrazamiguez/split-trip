package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BrandMarkLockupSizeTest {

    @Test
    fun `DEFAULT lockup size uses 28dp icon and 24sp headline typography`() {
        assertEquals(28.dp, BrandMarkLockupSize.DEFAULT.iconSize)
        assertEquals(24.sp, BrandMarkLockupSize.DEFAULT.fontSize)
        assertEquals(30.sp, BrandMarkLockupSize.DEFAULT.lineHeight)
        assertEquals((-0.48).sp, BrandMarkLockupSize.DEFAULT.letterSpacing)
    }

    @Test
    fun `COMPACT lockup size uses smaller 22dp icon and 20sp headline typography than DEFAULT`() {
        assertEquals(22.dp, BrandMarkLockupSize.COMPACT.iconSize)
        assertEquals(20.sp, BrandMarkLockupSize.COMPACT.fontSize)
        assertEquals(24.sp, BrandMarkLockupSize.COMPACT.lineHeight)
        assertEquals((-0.40).sp, BrandMarkLockupSize.COMPACT.letterSpacing)
        assertTrue(BrandMarkLockupSize.COMPACT.iconSize < BrandMarkLockupSize.DEFAULT.iconSize)
        assertTrue(BrandMarkLockupSize.COMPACT.fontSize < BrandMarkLockupSize.DEFAULT.fontSize)
    }
}
