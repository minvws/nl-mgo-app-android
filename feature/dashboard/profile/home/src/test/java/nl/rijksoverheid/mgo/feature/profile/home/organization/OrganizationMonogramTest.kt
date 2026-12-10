package nl.rijksoverheid.mgo.feature.profile.home.organization

import org.junit.Assert.assertEquals
import org.junit.Test

internal class OrganizationMonogramTest {
  @Test
  fun testOneWordUsesTheFirstTwoLetters() {
    assertEquals("LE", getMonogram("Lentis"))
  }

  @Test
  fun testMultipleWordsUseTheFirstLetterOfTheFirstTwoWords() {
    assertEquals("HB", getMonogram("Huisartsenpraktijk Boddeus en Steenbergen"))
    assertEquals("RV", getMonogram("Rijksinstituut voor Volksgezondheid en Milieu (RIVM)"))
  }

  @Test
  fun testPunctuationAndExtraSpacesAreIgnored() {
    assertEquals("TD", getMonogram("  't  Dijkhuis "))
  }

  @Test
  fun testOneLetterWordUsesThatLetter() {
    assertEquals("A", getMonogram("A"))
  }

  @Test
  fun testEmptyNameHasNoMonogram() {
    assertEquals("", getMonogram(" "))
  }
}
