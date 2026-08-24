package io.nekohasekai.sagernet.fmt.ssh

import io.nekohasekai.sagernet.bg.CloudflaredRunner
import moe.matsuri.nb4a.SingBoxOptions
import moe.matsuri.nb4a.utils.listByLineOrComma

fun buildSingBoxOutboundSSHBean(bean: SSHBean): SingBoxOptions.Outbound_SSHOptions {
    return SingBoxOptions.Outbound_SSHOptions().apply {
        type = "ssh"
        if (bean.useCloudflareAccess == true) {
            // Endpoint is rewritten to the local cloudflared access-tcp listener.
            // See CloudflaredRunner.
            server = "127.0.0.1"
            server_port = CloudflaredRunner.portFor(bean.serverAddress, bean.serverPort)
        } else {
            server = bean.serverAddress
            server_port = bean.serverPort
        }
        user = bean.username
        if (bean.publicKey.isNotBlank()) {
            host_key = bean.publicKey.listByLineOrComma()
        }
        when (bean.authType) {
            SSHBean.AUTH_TYPE_PRIVATE_KEY -> {
                private_key = bean.privateKey
                private_key_passphrase = bean.privateKeyPassphrase
            }
            else -> {
                password = bean.password
            }
        }
    }
}
