package hu.zsphone.dialer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.ui.theme.OneUi

/** Kör alakú avatar a név kezdőbetűjével (vagy ember ikonnal, ha nincs név). */
@Composable
fun Avatar(name: String?, key: String, size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(OneUi.avatarColor(key)),
        contentAlignment = Alignment.Center,
    ) {
        val initial = name?.trim()?.firstOrNull { it.isLetter() }?.uppercaseChar()
        if (initial != null) {
            Text(
                initial.toString(),
                color = Color.White,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Medium,
            )
        } else {
            Icon(Icons.Filled.Person, null, tint = Color.White, modifier = Modifier.size(size * 0.6f))
        }
    }
}

/**
 * One UI csoportosított kártya: az egymás után következő sorok egy közös,
 * lekerekített kártyát alkotnak (csak az első/utolsó sor sarka kerek).
 */
@Composable
fun Modifier.groupedCard(index: Int, count: Int): Modifier {
    val r = OneUi.CardRadius
    val shape = RoundedCornerShape(
        topStart = if (index == 0) r else 0.dp,
        topEnd = if (index == 0) r else 0.dp,
        bottomStart = if (index == count - 1) r else 0.dp,
        bottomEnd = if (index == count - 1) r else 0.dp,
    )
    return this
        .padding(horizontal = 12.dp)
        .clip(shape)
        .background(MaterialTheme.colorScheme.surface)
}

/** One UI nagy címsor a lista tetején (a képernyő felső harmada). */
@Composable
fun LargeTitle(title: String, subtitle: String? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(horizontal = 28.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom,
    ) {
        Text(title, fontSize = 34.sp, color = MaterialTheme.colorScheme.onBackground)
        if (subtitle != null) {
            Text(subtitle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
fun SectionLabel(text: String) {
    Row(Modifier.padding(start = 28.dp, top = 18.dp, bottom = 8.dp)) {
        Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(4.dp))
    }
}

@Composable
fun RowDivider() {
    Box(
        Modifier
            .padding(start = 76.dp, end = 20.dp)
            .fillMaxWidth()
            .height(0.7.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}
