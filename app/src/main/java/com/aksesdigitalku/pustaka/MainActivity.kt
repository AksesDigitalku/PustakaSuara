package com.aksesdigitalku.pustaka

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.*
import android.webkit.*

class MainActivity : Activity() {
    private var picker: ValueCallback<Array<Uri>>? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Player.init(this)
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = true
        web.addJavascriptInterface(Bridge(), "Android")
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                picker?.onReceiveValue(null)
                picker = cb
                startActivityForResult(Intent(Intent.ACTION_GET_CONTENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 2)
                return true
            }
        }
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        picker?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data))
        picker = null
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { moveTaskToBack(true) }

    class Bridge {
        @JavascriptInterface fun voices(l: String) = Player.voices(l)
        @JavascriptInterface fun setBook(j: String) { Player.main.post { Player.setBook(j) } }
        @JavascriptInterface fun play(c: Int, i: Int, l: String, v: String, r: Float) {
            Player.main.post { Player.play(c, i, l, v, r) }
        }
        @JavascriptInterface fun pause() { Player.main.post { Player.pause() } }
        @JavascriptInterface fun state() = "{\"c\":${Player.c},\"i\":${Player.i},\"playing\":${Player.playing}}"
    }
}
