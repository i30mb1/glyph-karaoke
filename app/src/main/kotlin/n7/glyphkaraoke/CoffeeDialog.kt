package n7.glyphkaraoke

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import n7.glyph.ui.components.N7Button
import n7.glyph.ui.components.N7ButtonVariant
import n7.glyph.ui.components.N7Card
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7Type
import n7.glyph.ui.R as KitR

/**
 * "Buy a coffee", in few words (owner, 15.12.2026): the two things it gives, colour and the finales, and the button. The kit's
 * own dialog says more and promises a cup on the matrix, which this app does not show. [price] null: not known yet.
 */
@Composable
fun CoffeeDialog(owned: Boolean, price: String?, onBuy: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        N7Card(Modifier.widthIn(max = 400.dp).fillMaxWidth()) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(if (owned) KitR.string.n7_supporter_thanks else R.string.coffee_title), style = N7Type.Title, color = N7Colors.Ink)
                for (perk in listOf(R.string.setting_color, R.string.coffee_finale)) {
                    Text("✦  " + stringResource(perk), style = N7Type.BodyS, color = N7Colors.InkMuted)
                }
                if (!owned) N7Button(
                    text = if (price != null) stringResource(KitR.string.n7_supporter_buy, price) else stringResource(KitR.string.n7_supporter_unavailable),
                    variant = N7ButtonVariant.Primary,
                    enabled = price != null,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onBuy,
                )
                N7Button(
                    text = stringResource(KitR.string.n7_supporter_close),
                    variant = N7ButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onDismiss,
                )
            }
        }
    }
}
