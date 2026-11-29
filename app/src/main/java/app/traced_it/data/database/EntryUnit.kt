package app.traced_it.data.database

import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.traced_it.R
import app.traced_it.data.extensions.toDoubleOrNull
import app.traced_it.ui.components.TestTags
import app.traced_it.ui.theme.Blue
import app.traced_it.ui.theme.Darkest
import app.traced_it.ui.theme.Green
import app.traced_it.ui.theme.Orange
import app.traced_it.ui.theme.Red
import app.traced_it.ui.theme.Spacing
import app.traced_it.ui.theme.Yellow
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.text.NumberFormat

private val numberFormat: NumberFormat = NumberFormat.getNumberInstance()
private val placeholderNumberFormat: NumberFormat = NumberFormat.getNumberInstance().apply { minimumFractionDigits = 1 }

interface EntryUnitChoice {
    val value: Double

    fun getName(resources: Resources): String

    @Composable
    fun EntryText(content: String, modifier: Modifier) {
        Text("$content (${getName(LocalResources.current)})", modifier)
    }

    @Composable
    fun Value(selectedValue: Double?) {
        Text(getName(LocalResources.current))
    }
}

data class EntryUnitChoices(
    val choices: ImmutableList<EntryUnitChoice>,
    val hasBackground: Boolean = true,
    val hasBorder: Boolean = true,
)

fun EntryUnitChoices.findByValue(value: Double?): EntryUnitChoice? =
    choices.firstOrNull { it.value == value }

fun EntryUnitChoices.findByName(resources: Resources, name: String): EntryUnitChoice? =
    choices.firstOrNull { it.getName(resources) == name }

sealed interface EntryUnit {
    val id: String

    @Suppress("SameReturnValue")
    val choices: EntryUnitChoices? get() = null

    @Suppress("SameReturnValue")
    val default: Double get() = 0.0

    val placeholder: String get() = placeholderNumberFormat.format(default)

    fun getName(resources: Resources): String

    fun format(resources: Resources, value: Double): String =
        choices?.findByValue(value)?.getName(resources) ?: numberFormat.format(value)

    fun parse(resources: Resources, value: String): Double =
        choices?.findByName(resources, value)?.value ?: numberFormat.toDoubleOrNull(value) ?: default

    fun serialize(value: Double): String = value.toString()

    fun deserialize(value: String): Double = value.toDoubleOrNull() ?: default

    @Composable
    fun EntryText(content: String, value: Double, modifier: Modifier) {
        choices?.findByValue(value)
            ?.apply { EntryText(content, modifier) }
            ?: Text("$content (${format(LocalResources.current, value)})", modifier)
    }

    companion object {
        @Suppress("unused")
        val Saver = run {
            val idKey = "id"
            mapSaver(
                save = { mapOf(idKey to it.id) },
                restore = {
                    val id = it[idKey] as? String ?: return@mapSaver null
                    units.firstOrNull { unit -> unit.id == id }
                },
            )
        }
    }
}

sealed interface ActiveEntryUnit : EntryUnit

sealed interface LegacyEntryUnit : EntryUnit {
    val replacedWith: ActiveEntryUnit
}

data object ClothingSizeUnit : ActiveEntryUnit {
    override val id = "CLOTHING_SIZE"

    override val choices = EntryUnitChoices(
        persistentListOf(
            object : EntryUnitChoice {
                override val value = 0.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_clothing_choice_xs)
            },
            object : EntryUnitChoice {
                override val value = 1.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_clothing_choice_s)
            },
            object : EntryUnitChoice {
                override val value = 2.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_clothing_choice_m)
            },
            object : EntryUnitChoice {
                override val value = 3.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_clothing_choice_l)
            },
            object : EntryUnitChoice {
                override val value = 4.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_clothing_choice_xl)
            },
        )
    )

    override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_clothing_name)
}

interface ColorUnitChoice : EntryUnitChoice {
    val containerColor: Color
    val contentColor: Color get() = Darkest

    @Composable
    override fun EntryText(content: String, modifier: Modifier) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val inlineContentText = getName(LocalResources.current)
        val inlineContentStyle =
            MaterialTheme.typography.labelSmall.copy(lineHeight = LocalTextStyle.current.lineHeight)
        val inlineContentSize = remember { textMeasurer.measure(inlineContentText, inlineContentStyle).size }
        val inlineContentHorizontalPadding = 5.dp
        Text(
            buildAnnotatedString {
                append("$content ")
                appendInlineContent(INLINE_CONTENT_ID, inlineContentText)
            },
            modifier,
            inlineContent = mapOf(
                INLINE_CONTENT_ID to InlineTextContent(
                    Placeholder(
                        width = with(density) { (inlineContentSize.width + 2 * inlineContentHorizontalPadding.toPx()).toSp() },
                        height = with(density) { inlineContentSize.height.toSp() },
                        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                    )
                ) { alternateText ->
                    Text(
                        alternateText,
                        Modifier
                            .fillMaxSize()
                            .background(containerColor, MaterialTheme.shapes.extraSmall)
                            .padding(horizontal = inlineContentHorizontalPadding)
                            .semantics { hideFromAccessibility() }
                            .testTag(TestTags.entryListItemColor(value)),
                        color = contentColor,
                        style = inlineContentStyle,
                    )
                }
            ),
        )
    }

    @Composable
    override fun Value(selectedValue: Double?) {
        Box(
            Modifier
                .size(Spacing.inputHeight * 0.75f)
                .background(containerColor, MaterialTheme.shapes.extraSmall),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Text(
                getName(LocalResources.current),
                color = contentColor,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }

    private companion object {
        private const val INLINE_CONTENT_ID = "amountId"
    }
}

data object ColorUnit : ActiveEntryUnit {
    override val id = "COLOR"

    override val choices = EntryUnitChoices(
        persistentListOf(
            object : ColorUnitChoice {
                override val value = 0.0
                override val containerColor = Red

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_color_red)
            },
            object : ColorUnitChoice {
                override val value = 1.0
                override val containerColor = Orange

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_color_orange)
            },
            object : ColorUnitChoice {
                override val value = 2.0
                override val containerColor = Yellow

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_color_yellow)
            },
            object : ColorUnitChoice {
                override val value = 3.0
                override val containerColor = Green

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_color_green)
            },
            object : ColorUnitChoice {
                override val value = 4.0
                override val containerColor = Blue

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_color_blue)
            },
        ),
        hasBorder = false,
    )

    override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_color_name)
}

data object DoubleUnit : ActiveEntryUnit {
    override val id = "DOUBLE"

    override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_double_name)
}

interface EmoticonUnitChoice : EntryUnitChoice {
    @Composable
    override fun EntryText(content: String, modifier: Modifier) {
        Text("$content ${getName(LocalResources.current)}", modifier)
    }

    @Composable
    override fun Value(selectedValue: Double?) {
        Text(getName(LocalResources.current), fontSize = 30.sp)
    }
}

data object EmoticonUnit : ActiveEntryUnit {
    override val id = "EMOTICON"

    override val choices = EntryUnitChoices(
        persistentListOf(
            object : EmoticonUnitChoice {
                override val value = 0.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_emoticon_very_sad)
            },
            object : EmoticonUnitChoice {
                override val value = 1.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_emoticon_sad)
            },
            object : EmoticonUnitChoice {
                override val value = 2.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_emoticon_neutral)
            },
            object : EmoticonUnitChoice {
                override val value = 3.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_emoticon_happy)
            },
            object : EmoticonUnitChoice {
                override val value = 4.0

                override fun getName(resources: Resources) =
                    resources.getString(R.string.entry_unit_emoticon_very_happy)
            },
        )
    )

    override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_emoticon_name)
}

interface FractionUnitChoice : EntryUnitChoice {
    val fontSize: TextUnit get() = 24.sp

    @Composable
    override fun Value(selectedValue: Double?) {
        Text(getName(LocalResources.current), fontSize = fontSize, fontWeight = FontWeight.Light)
    }
}

data object FractionUnit : ActiveEntryUnit {
    override val id = "FRACTION"

    override val choices = EntryUnitChoices(
        persistentListOf(
            object : FractionUnitChoice {
                override val value = 0.25

                override fun getName(resources: Resources) =
                    resources.getString(R.string.entry_unit_fraction_choice_one_quarter)
            },
            object : FractionUnitChoice {
                override val value = 0.333

                override fun getName(resources: Resources) =
                    resources.getString(R.string.entry_unit_fraction_choice_one_third)
            },
            object : FractionUnitChoice {
                override val value = 0.5

                override fun getName(resources: Resources) =
                    resources.getString(R.string.entry_unit_fraction_choice_one_half)
            },
            object : FractionUnitChoice {
                override val value = 0.75

                override fun getName(resources: Resources) =
                    resources.getString(R.string.entry_unit_fraction_choice_three_quarters)
            },
            object : FractionUnitChoice {
                override val value = 1.0
                override val fontSize = 18.sp

                override fun getName(resources: Resources) =
                    resources.getString(R.string.entry_unit_fraction_choice_whole)
            },
        )
    )

    override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_fraction_name)
}

interface StarUnitChoice : EntryUnitChoice {
    override fun getName(resources: Resources) =
        try {
            resources.getString(R.string.entry_unit_star_yes).repeat(value.toInt()) +
                resources.getString(R.string.entry_unit_star_no).repeat(MAX_VALUE - value.toInt())
        } catch (_: IllegalStateException) {
            value.toString()
        }

    @Composable
    private fun getContentDescription(selectedValue: Double?): String {
        val selectedValue = selectedValue?.toInt() ?: 0
        return pluralStringResource(
            R.plurals.entry_unit_star_description,
            selectedValue,
            selectedValue,
            MAX_VALUE
        )
    }

    @Composable
    override fun EntryText(content: String, modifier: Modifier) {
        val contentDescription = getContentDescription(value)
        Text(
            "$content ${getName(LocalResources.current)}",
            modifier.semantics { this.contentDescription = "$content, $contentDescription" },
        )
    }

    @Composable
    override fun Value(selectedValue: Double?) {
        val contentDescription = getContentDescription(selectedValue)
        Text(
            stringResource(
                if (selectedValue != null && selectedValue >= value) {
                    R.string.entry_unit_star_yes
                } else {
                    R.string.entry_unit_star_no
                }
            ),
            Modifier
                .offset(y = (-3).dp)
                .clearAndSetSemantics { this.contentDescription = contentDescription },
            fontSize = 36.sp,
        )
    }

    companion object {
        const val MAX_VALUE = 5
    }
}

data object StarUnit : ActiveEntryUnit {
    override val id = "STAR"

    override val choices = EntryUnitChoices(
        persistentListOf(
            object : StarUnitChoice {
                override val value = 1.0
            },
            object : StarUnitChoice {
                override val value = 2.0
            },
            object : StarUnitChoice {
                override val value = 3.0
            },
            object : StarUnitChoice {
                override val value = 4.0
            },
            object : StarUnitChoice {
                override val value = 5.0
            },
        ),
        hasBackground = false,
        hasBorder = false,
    )

    override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_star_name)
}

data object SmallNumbersChoiceUnit : LegacyEntryUnit {
    override val id = "SMALL_NUMBERS_CHOICE"

    override val choices = EntryUnitChoices(
        persistentListOf(
            object : EntryUnitChoice {
                override val value = 1.0
                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_portion_choice_1)
            },
            object : EntryUnitChoice {
                override val value = 2.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_portion_choice_2)
            },
            object : EntryUnitChoice {
                override val value = 3.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_portion_choice_3)
            },
            object : EntryUnitChoice {
                override val value = 4.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_portion_choice_4)
            },
            object : EntryUnitChoice {
                override val value = 5.0

                override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_portion_choice_5)
            },
        )
    )

    override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_portion_name)

    override val replacedWith = DoubleUnit
}

data object NoneUnit : EntryUnit {
    override val id = "NONE"

    override fun getName(resources: Resources) = resources.getString(R.string.entry_unit_none_name)

    override fun format(resources: Resources, value: Double) = ""

    override fun parse(resources: Resources, value: String) = default

    @Composable
    override fun EntryText(content: String, value: Double, modifier: Modifier) {
        Text(content, modifier)
    }
}

fun EntryUnit.toActiveUnit(defaultUnit: ActiveEntryUnit): ActiveEntryUnit =
    when (this) {
        is NoneUnit -> defaultUnit
        is ActiveEntryUnit -> this
        is LegacyEntryUnit -> this.replacedWith
    }

/**
 * All existing units (active and legacy) in the order that should be displayed in the UI.
 *
 * Legacy units will be replaced with active ones in the UI.
 */
val units = persistentListOf(
    ClothingSizeUnit,
    EmoticonUnit,
    ColorUnit,
    StarUnit,
    FractionUnit,
    DoubleUnit,
    SmallNumbersChoiceUnit,
    NoneUnit,
)
