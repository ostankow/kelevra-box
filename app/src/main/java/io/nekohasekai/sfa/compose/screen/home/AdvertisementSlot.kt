package io.nekohasekai.sfa.compose.screen.home

import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class AppAdvertisement(val title:String,val image:String,val link:String,val background:String)
private data class AdvertisingSettings(val enabled:Boolean,val interval:Int,val items:List<AppAdvertisement>)
private fun decodeAdvertising(raw:String):AdvertisingSettings {
    require(raw.length<=2*1024*1024)
    val root=JSONObject(raw);val array=root.getJSONArray("items");require(array.length()<=10)
    val interval=root.getInt("interval_seconds");require(interval in 5..300)
    val items=(0 until array.length()).map { i ->
        val x=array.getJSONObject(i);val link=x.getString("link");val url=URL(link)
        require(url.protocol=="https" && url.host.isNotBlank() && url.userInfo==null)
        val image=x.getString("image");require(image.length<=180000 && (image.startsWith("data:image/png;base64,") || image.startsWith("data:image/webp;base64,")))
        AppAdvertisement(x.getString("title"),image,link,x.optString("background","#10212B"))
    }
    return AdvertisingSettings(root.getBoolean("enabled"),interval,items)
}

@Composable
fun AdvertisementSlot(modifier:Modifier=Modifier) {
    val context=LocalContext.current
    val uri=LocalUriHandler.current
    val preferences=remember {context.getSharedPreferences("kelevra-advertising",0)}
    var settings by remember { mutableStateOf(runCatching {decodeAdvertising(preferences.getString("settings",null) ?: "")}.getOrNull()) }
    var reachable by remember { mutableStateOf(false) }
    var internet by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        val manager=context.getSystemService(ConnectivityManager::class.java)
        while(true) {
            internet=manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)==true
            tick++;delay(1000)
        }
    }
    LaunchedEffect(Unit) {
        while(true) {
            val result=withContext(Dispatchers.IO) {runCatching {
                val connection=URL("https://vpn.195-10-227-82.sslip.io:8443/panel/api/v1/ads/public?platform=android").openConnection() as HttpURLConnection
                try {
                    connection.connectTimeout=6000;connection.readTimeout=6000;connection.instanceFollowRedirects=false
                    connection.setRequestProperty("Accept","application/json")
                    require(connection.responseCode==200)
                    val raw=connection.inputStream.use { input ->
                        val output=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
                        while(true){val n=input.read(buffer);if(n<0)break;require(output.size()+n<=2*1024*1024);output.write(buffer,0,n)}
                        output.toString("UTF-8")
                    }
                    val value=decodeAdvertising(raw)
                    preferences.edit().putString("settings",raw).apply();value
                } finally {connection.disconnect()}
            }}
            result.onSuccess {settings=it;reachable=true}.onFailure {reachable=false}
            delay(60000)
        }
    }
    val config=settings
    if(!internet || !reachable) {OrganizationLogo(modifier);return}
    if(config==null || !config.enabled || config.items.isEmpty())return
    val item=config.items[(tick/config.interval)%config.items.size]
    val bitmap=remember(item.image) {runCatching {
        val data=Base64.decode(item.image.substringAfter(','),Base64.DEFAULT);require(data.size<=128*1024)
        val bounds=BitmapFactory.Options().apply {inJustDecodeBounds=true};BitmapFactory.decodeByteArray(data,0,data.size,bounds)
        require(bounds.outWidth in 1..2048 && bounds.outHeight in 1..2048)
        BitmapFactory.decodeByteArray(data,0,data.size)?.asImageBitmap()
    }.getOrNull()}
    if(bitmap==null){OrganizationLogo(modifier);return}
    val background=remember(item.background){runCatching {if(item.background=="transparent")Color.Transparent else Color(android.graphics.Color.parseColor(item.background))}.getOrDefault(Color(0xFF10212B))}
    Column(modifier.width(122.dp).background(background,RoundedCornerShape(8.dp)).clickable {uri.openUri(item.link)}.padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Image(bitmap,item.title,Modifier.width(114.dp).height(74.dp),contentScale=ContentScale.Fit)
        Text("реклама",fontSize=8.sp,color=if(item.background=="transparent" || item.background.uppercase()=="#10212B")Color.White.copy(alpha=.65f) else Color.Black.copy(alpha=.65f))
    }
}
