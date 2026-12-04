package io.nekohasekai.sfa.compose.screen.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OrganizationLogo(modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    val turquoise = Color(0xFF00E0D9)
    Column(
        modifier.width(116.dp)
            .semantics { contentDescription = "Новые люди Керчь, реклама. Открыть страницу ВКонтакте" }
            .clickable { uri.openUri("https://vk.ru/newpeoplekerch") }
            .padding(3.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Text("ПАРТИЯ", color = Color.White, fontSize = 7.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Text("НОВЫЕ", color = Color.White, fontSize = 23.sp, lineHeight = 24.sp, fontWeight = FontWeight.Black)
            Box(Modifier.width(108.dp).height(29.dp), contentAlignment = Alignment.Center) {
                Text("ЛЮДИ", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
                Canvas(Modifier.fillMaxSize()) {
                    rotate(-11f) {
                        drawOval(turquoise, topLeft = Offset(0f, 1.dp.toPx()), size = Size(size.width, size.height - 2.dp.toPx()), style = Stroke(2.dp.toPx()))
                    }
                }
            }
        }
        Text("КЕРЧЬ", color = turquoise, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text("реклама", color = Color.White.copy(alpha = 0.65f), fontSize = 8.sp)
    }
}
