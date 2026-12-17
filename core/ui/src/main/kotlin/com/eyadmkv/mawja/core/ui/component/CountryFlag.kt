package com.eyadmkv.mawja.core.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.ui.R

/**
 * A country's flag: the flag itself, rounded to the app's corner radius and nothing else.
 *
 * The artwork comes from a permissively licensed flag set, stored as 128x96 images and drawn at
 * 24x18dp, which is sharp at every density without shipping a font or an emoji typeface. The corner
 * is the app's 4dp radius scaled down for a 24dp element, so it belongs to the same language as
 * the station tiles rather than being its own shape.
 */
@Composable
fun CountryFlag(
    countryCode: String,
    modifier: Modifier = Modifier,
) {
    val res = flagDrawable(countryCode) ?: return
    Image(
        painter = painterResource(res),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(width = 24.dp, height = 18.dp)
            .clip(RoundedCornerShape(3.dp)),
    )
}

/**
 * The flag artwork for a country code, or null when we have none, so a caller can fall back to the
 * name alone instead of drawing a gap.
 */
@DrawableRes
fun flagDrawable(countryCode: String): Int? = when (countryCode.uppercase()) {
    "EG" -> R.drawable.flag_eg
    "SA" -> R.drawable.flag_sa
    "AE" -> R.drawable.flag_ae
    "KW" -> R.drawable.flag_kw
    "QA" -> R.drawable.flag_qa
    "BH" -> R.drawable.flag_bh
    "OM" -> R.drawable.flag_om
    "JO" -> R.drawable.flag_jo
    "LB" -> R.drawable.flag_lb
    "SY" -> R.drawable.flag_sy
    "PS" -> R.drawable.flag_ps
    "IQ" -> R.drawable.flag_iq
    "YE" -> R.drawable.flag_ye
    "SD" -> R.drawable.flag_sd
    "LY" -> R.drawable.flag_ly
    "TN" -> R.drawable.flag_tn
    "DZ" -> R.drawable.flag_dz
    "MA" -> R.drawable.flag_ma
    "MR" -> R.drawable.flag_mr
    "SO" -> R.drawable.flag_so
    "TR" -> R.drawable.flag_tr
    "GB" -> R.drawable.flag_gb
    "FR" -> R.drawable.flag_fr
    "DE" -> R.drawable.flag_de
    "US" -> R.drawable.flag_us
    else -> null
}
