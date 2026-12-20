package com.hongfu.bleradar

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient

class MainActivity : Activity() {
    private val targetName = "HONGFU-FINDER"
    private lateinit var web: WebView
    private lateinit var adapter: BluetoothAdapter
    private var scanner: BluetoothLeScanner? = null
    private var scanning = false
    private var lastSeen = 0L
    private val handler = Handler(Looper.getMainLooper())

    private val callback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val name = result.scanRecord?.deviceName
            if (name == targetName) {
                lastSeen = System.currentTimeMillis()
                val value = result.rssi
                runOnUiThread { web.evaluateJavascript("window.onBleReading($value)", null) }
            }
        }
        override fun onScanFailed(errorCode: Int) {
            runOnUiThread { state("扫描失败，错误代码：$errorCode") }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        adapter = (getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webChromeClient = WebChromeClient()
        web.webViewClient = WebViewClient()
        web.addJavascriptInterface(Bridge(), "AndroidBle")
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
        requestPermissionsIfNeeded()
        handler.post(ticker)
    }

    private fun requestPermissionsIfNeeded() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 31) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.BLUETOOTH_SCAN)
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.BLUETOOTH_CONNECT)
        } else if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (needed.isNotEmpty()) requestPermissions(needed.toTypedArray(), 101)
    }

    private fun state(message: String) {
        val safe = org.json.JSONObject.quote(message)
        web.evaluateJavascript("window.onBleState($safe)", null)
    }

    @SuppressLint("MissingPermission")
    private fun startRealScan() {
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionsIfNeeded(); state("请授予附近设备权限"); return
        }
        if (!adapter.isEnabled) { state("请先打开手机蓝牙"); return }
        try {
            scanner = adapter.bluetoothLeScanner
            val filter = ScanFilter.Builder().setDeviceName(targetName).build()
            val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).setReportDelay(0).build()
            scanner?.startScan(listOf(filter), settings, callback)
            scanning = true
            lastSeen = 0L
            state("正在真实扫描 $targetName")
        } catch (e: Exception) { state("启动扫描失败：${e.message}") }
    }

    @SuppressLint("MissingPermission")
    private fun stopRealScan() {
        try { scanner?.stopScan(callback) } catch (_: Exception) {}
        scanning = false
        state("扫描已停止")
    }

    inner class Bridge {
        @JavascriptInterface fun startScan() { runOnUiThread { startRealScan() } }
        @JavascriptInterface fun stopScan() { runOnUiThread { stopRealScan() } }
    }

    private val ticker = object : Runnable {
        override fun run() {
            if (scanning && lastSeen != 0L && System.currentTimeMillis() - lastSeen > 3500) {
                web.evaluateJavascript("window.onBleLost()", null)
            } else if (scanning && lastSeen == 0L) {
                state("正在搜索 $targetName …")
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onDestroy() {
        stopRealScan()
        handler.removeCallbacks(ticker)
        web.destroy()
        super.onDestroy()
    }
}
