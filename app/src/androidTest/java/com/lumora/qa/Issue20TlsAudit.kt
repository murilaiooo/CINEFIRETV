package com.lumora.qa

import android.app.Instrumentation
import com.lumora.scraper.utils.DnsResolver
import com.lumora.scraper.utils.NetworkClient
import okhttp3.OkHttpClient
import java.lang.reflect.Proxy
import java.security.cert.Certificate
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.SSLSession
import javax.net.ssl.X509TrustManager

/** Local certificate validation only: no socket, DNS lookup or provider request. */
internal object Issue20TlsAudit {
    fun run(instrumentation: Instrumentation): String {
        val certificate = instrumentation.context.assets.open("issue20-untrusted-certificate.pem").use {
            CertificateFactory.getInstance("X.509").generateCertificate(it) as X509Certificate
        }
        val session = Proxy.newProxyInstance(
            SSLSession::class.java.classLoader, arrayOf(SSLSession::class.java),
        ) { _, method, _ ->
            when (method.name) {
                "getPeerCertificates" -> arrayOf<Certificate>(certificate)
                "getPeerHost" -> "fixture.example.invalid"
                "isValid" -> true
                else -> null
            }
        } as SSLSession
        val dnsClientField = DnsResolver.javaClass.getDeclaredField("client").apply { isAccessible = true }
        fun providerClient(nestedService: String): OkHttpClient {
            val service = Class.forName(nestedService)
            val companion = service.getDeclaredField("Companion").apply { isAccessible = true }.get(null)
            val factory = companion.javaClass.getDeclaredMethod("getUnsafeOkHttpClient").apply { isAccessible = true }
            return factory.invoke(companion) as OkHttpClient
        }
        val clients = listOf(
            "DoH" to (dnsClientField.get(DnsResolver) as OkHttpClient),
            "legacy scraper" to NetworkClient.trustAll,
            "AniWorld fallback" to providerClient("com.lumora.scraper.providers.AniWorldProvider\$Service"),
            "SerienStream fallback" to providerClient("com.lumora.scraper.providers.SerienStreamProvider\$SerienStreamService"),
        )
        val failures = mutableListOf<String>()
        for ((label, client) in clients) {
            if (client.hostnameVerifier.verify("attacker.example.invalid", session)) {
                failures += "$label accepts unrelated hostname"
            }
            val field = OkHttpClient::class.java.getDeclaredField("x509TrustManager").apply { isAccessible = true }
            val manager = field.get(client) as X509TrustManager
            try {
                manager.checkServerTrusted(arrayOf(certificate), "RSA")
                failures += "$label accepts untrusted self-signed certificate"
            } catch (_: CertificateException) {
                // Required: this synthetic leaf has no trusted certificate path.
            }
        }
        check(failures.isEmpty()) { failures.joinToString("; ") }
        return "PASS screen=tls clients=${clients.size} unrelatedHostnameRejected=true untrustedCertificateRejected=true networkRequests=0"
    }
}