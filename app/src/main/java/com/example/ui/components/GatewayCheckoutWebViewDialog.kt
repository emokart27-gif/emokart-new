package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.payment.ActiveGatewayCheckoutSession
import com.example.payment.GatewayEnvironmentMode
import com.example.payment.GatewayPaymentCallbackResult
import com.example.payment.GatewayPaymentMethod
import com.example.payment.PaymentGatewayProvider
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Hardened in-app WebView dialog that launches Razorpay Standard Checkout or Paytm JS Checkout
 * using authoritative server-created order IDs / transaction tokens, and returns signed payment
 * callbacks for server-side cryptographic verification before confirming any food order.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GatewayCheckoutWebViewDialog(
    session: ActiveGatewayCheckoutSession,
    onPaymentSuccess: (GatewayPaymentCallbackResult) -> Unit,
    onPaymentFailed: (String) -> Unit,
    onPaymentCancelled: () -> Unit
) {
    val init = session.initResponse ?: return
    val scope = rememberCoroutineScope()
    var isLoadingPage by remember { mutableStateOf(true) }
    var callbackHandled by remember { mutableStateOf(false) }

    val baseOrigin = remember(init.gateway, init.mode) {
        when (init.gateway) {
            PaymentGatewayProvider.RAZORPAY -> "https://checkout.razorpay.com"
            PaymentGatewayProvider.PAYTM -> if (init.mode == GatewayEnvironmentMode.LIVE) {
                "https://securegw.paytm.in"
            } else {
                "https://securegw-stage.paytm.in"
            }
        }
    }

    val htmlPayload = remember(session.orderId, init.gatewayOrderId, init.txnToken) {
        when (init.gateway) {
            PaymentGatewayProvider.RAZORPAY -> buildRazorpayCheckoutHtml(session)
            PaymentGatewayProvider.PAYTM -> buildPaytmCheckoutHtml(session)
        }
    }

    Dialog(
        onDismissRequest = {
            if (!callbackHandled) {
                callbackHandled = true
                onPaymentCancelled()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().testTag("gateway_checkout_webview_dialog"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Secure Checkout",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "${init.gateway.displayName} Secure Checkout",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (init.mode == GatewayEnvironmentMode.SANDBOX) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                "TEST",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "${FormatUtils.inr(init.amountInr)} • ${session.preferredMethod.label} • Order #${session.orderId.takeLast(6)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (!callbackHandled) {
                                    callbackHandled = true
                                    onPaymentCancelled()
                                }
                            },
                            modifier = Modifier.testTag("gateway_checkout_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel Payment")
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    var webViewRef by remember { mutableStateOf<WebView?>(null) }
                    var webViewUnavailable by remember { mutableStateOf(false) }

                    DisposableEffect(Unit) {
                        onDispose {
                            runCatching {
                                webViewRef?.apply {
                                    removeJavascriptInterface("EmoKartPayBridge")
                                    stopLoading()
                                    destroy()
                                }
                            }
                            webViewRef = null
                        }
                    }

                    if (webViewUnavailable) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Android System WebView is unavailable or currently updating on this device. Please update WebView from Google Play or choose Cash on Delivery.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            runCatching {
                            WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
                            WebView(ctx).apply {
                                webViewRef = this
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    @Suppress("DEPRECATION")
                                    allowFileAccessFromFileURLs = false
                                    @Suppress("DEPRECATION")
                                    allowUniversalAccessFromFileURLs = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    setSupportMultipleWindows(false)
                                }

                                val jsBridge = object {
                                    @JavascriptInterface
                                    fun onRazorpaySuccess(paymentId: String, orderId: String, signature: String) {
                                        scope.launch(Dispatchers.Main) {
                                            if (!callbackHandled) {
                                                callbackHandled = true
                                                onPaymentSuccess(
                                                    GatewayPaymentCallbackResult(
                                                        orderId = session.orderId,
                                                        gateway = PaymentGatewayProvider.RAZORPAY,
                                                        gatewayOrderId = orderId.ifBlank { init.gatewayOrderId },
                                                        gatewayPaymentId = paymentId,
                                                        gatewaySignature = signature
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    @JavascriptInterface
                                    fun onPaytmResult(resultJson: String) {
                                        scope.launch(Dispatchers.Main) {
                                            if (callbackHandled) return@launch
                                            val parsed = runCatching { JSONObject(resultJson) }.getOrNull()
                                            val status = parsed?.optString("STATUS").orEmpty()
                                            val respMsg = parsed?.optString("RESPMSG").orEmpty()
                                            val txnId = parsed?.optString("TXNID").orEmpty()
                                            val checksum = parsed?.optString("CHECKSUMHASH").orEmpty()
                                            val rawMap = mutableMapOf<String, String>()
                                            parsed?.keys()?.forEach { k ->
                                                rawMap[k] = parsed.optString(k)
                                            }
                                            callbackHandled = true
                                            if (status.equals("TXN_SUCCESS", ignoreCase = true) ||
                                                status.equals("PENDING", ignoreCase = true)
                                            ) {
                                                onPaymentSuccess(
                                                    GatewayPaymentCallbackResult(
                                                        orderId = session.orderId,
                                                        gateway = PaymentGatewayProvider.PAYTM,
                                                        gatewayOrderId = parsed?.optString("ORDERID").orEmpty().ifBlank { init.gatewayOrderId },
                                                        gatewayPaymentId = txnId,
                                                        gatewaySignature = checksum,
                                                        rawParams = rawMap
                                                    )
                                                )
                                            } else {
                                                onPaymentFailed(respMsg.ifBlank { "Paytm payment failed ($status)." })
                                            }
                                        }
                                    }

                                    @JavascriptInterface
                                    fun onError(reason: String) {
                                        scope.launch(Dispatchers.Main) {
                                            if (!callbackHandled) {
                                                callbackHandled = true
                                                onPaymentFailed(reason.ifBlank { "${init.gateway.displayName} payment could not be completed." })
                                            }
                                        }
                                    }

                                    @JavascriptInterface
                                    fun onDismissed() {
                                        scope.launch(Dispatchers.Main) {
                                            if (!callbackHandled) {
                                                callbackHandled = true
                                                onPaymentCancelled()
                                            }
                                        }
                                    }
                                }

                                addJavascriptInterface(jsBridge, "EmoKartPayBridge")

                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoadingPage = false
                                    }

                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                        val uri = request?.url ?: return true
                                        val scheme = uri.scheme?.lowercase().orEmpty()
                                        // Allow UPI app deep links triggered from inside Razorpay / Paytm Checkout
                                        if (scheme in listOf("upi", "tez", "phonepe", "paytmmp", "gpay", "credpay")) {
                                            runCatching {
                                                ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            }
                                            return true
                                        }
                                        // Strictly permit only HTTPS navigations (block file://, content://, http://, javascript:)
                                        return scheme != "https"
                                    }
                                }

                                loadDataWithBaseURL(baseOrigin, htmlPayload, "text/html", "UTF-8", null)
                            }
                            }.getOrElse {
                                isLoadingPage = false
                                webViewUnavailable = true
                                android.view.View(ctx)
                            }
                        }
                    )
                    }

                    if (isLoadingPage) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    "Opening ${init.gateway.displayName} checkout...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildRazorpayCheckoutHtml(session: ActiveGatewayCheckoutSession): String {
    val init = session.initResponse ?: return ""
    val methodFlags = JSONObject().apply {
        put("upi", true)
        put("card", true)
        put("netbanking", true)
        put("wallet", true)
    }
    val preferred = when (session.preferredMethod) {
        GatewayPaymentMethod.UPI -> "upi"
        GatewayPaymentMethod.CARD -> "card"
        GatewayPaymentMethod.NETBANKING -> "netbanking"
        GatewayPaymentMethod.WALLET -> "wallet"
    }
    val optionsJson = JSONObject().apply {
        put("key", init.publishableKey)
        put("amount", init.amountPaise)
        put("currency", init.currency)
        put("name", "Aaharee")
        put("description", "Food Order from ${session.shopName} (#${session.orderId.takeLast(6)})")
        put("order_id", init.gatewayOrderId)
        put("method", methodFlags)
        put(
            "prefill",
            JSONObject().apply {
                put("name", session.customerName)
                put("email", session.customerEmail.ifBlank { "customer@emokart.app" })
                put("contact", session.customerPhone)
                put("method", preferred)
            }
        )
        put("theme", JSONObject().apply { put("color", "#E61E2A") })
    }.toString()

    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <script src="https://checkout.razorpay.com/v1/checkout.js"></script>
          <style>
            body { background:#08080A; color:#F5F5F7; font-family:sans-serif; display:flex; align-items:center; justify-content:center; height:100vh; margin:0; text-align:center; }
          </style>
        </head>
        <body>
          <div>
            <h3>Connecting to Razorpay...</h3>
            <p style="color:#9E9EA8;font-size:13px;">Do not press back while checkout initializes.</p>
          </div>
          <script>
            (function() {
              try {
                var options = $optionsJson;
                options.handler = function(response) {
                  EmoKartPayBridge.onRazorpaySuccess(
                    response.razorpay_payment_id || "",
                    response.razorpay_order_id || "",
                    response.razorpay_signature || ""
                  );
                };
                options.modal = {
                  ondismiss: function() { EmoKartPayBridge.onDismissed(); }
                };
                var rzp = new Razorpay(options);
                rzp.on('payment.failed', function(resp) {
                  var msg = (resp && resp.error && resp.error.description) ? resp.error.description : "Razorpay payment failed";
                  EmoKartPayBridge.onError(msg);
                });
                rzp.open();
              } catch (e) {
                EmoKartPayBridge.onError("Could not launch Razorpay Checkout: " + e.message);
              }
            })();
          </script>
        </body>
        </html>
    """.trimIndent()
}

private fun buildPaytmCheckoutHtml(session: ActiveGatewayCheckoutSession): String {
    val init = session.initResponse ?: return ""
    val host = if (init.mode == GatewayEnvironmentMode.LIVE) {
        "https://securegw.paytm.in"
    } else {
        "https://securegw-stage.paytm.in"
    }
    val safeMidUri = Uri.encode(init.publishableKey)
    val configJson = JSONObject().apply {
        put("root", "")
        put("flow", "DEFAULT")
        put(
            "data",
            JSONObject().apply {
                put("orderId", init.gatewayOrderId)
                put("token", init.txnToken)
                put("tokenType", "TXN_TOKEN")
                put("amount", String.format(java.util.Locale.US, "%.2f", init.amountInr))
            }
        )
        put(
            "merchant",
            JSONObject().apply {
                put("mid", init.publishableKey)
                put("name", "Aaharee")
                put("redirect", false)
            }
        )
    }.toString()

    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <script type="application/javascript" crossorigin="anonymous" src="$host/merchantpgpui/checkoutjs/merchants/$safeMidUri.js"></script>
          <style>
            body { background:#08080A; color:#F5F5F7; font-family:sans-serif; display:flex; align-items:center; justify-content:center; height:100vh; margin:0; text-align:center; }
          </style>
        </head>
        <body>
          <div>
            <h3>Connecting to Paytm...</h3>
            <p style="color:#9E9EA8;font-size:13px;">Securely launching Paytm Checkout.</p>
          </div>
          <script>
            function launchPaytm() {
              try {
                if (!window.Paytm || !window.Paytm.CheckoutJS) {
                  EmoKartPayBridge.onError("Paytm Checkout script failed to load.");
                  return;
                }
                var cfg = $configJson;
                cfg.handler = {
                  notifyMerchant: function(eventName, data) {
                    if (eventName === "APP_CLOSED") {
                      EmoKartPayBridge.onDismissed();
                    }
                  },
                  transactionStatus: function(paymentStatus) {
                    EmoKartPayBridge.onPaytmResult(JSON.stringify(paymentStatus || {}));
                  }
                };
                window.Paytm.CheckoutJS.init(cfg).then(function() {
                  window.Paytm.CheckoutJS.invoke();
                }).catch(function(err) {
                  EmoKartPayBridge.onError("Paytm init error: " + (err && err.message ? err.message : err));
                });
              } catch (e) {
                EmoKartPayBridge.onError("Paytm launch failed: " + e.message);
              }
            }
            window.addEventListener("load", launchPaytm);
          </script>
        </body>
        </html>
    """.trimIndent()
}
