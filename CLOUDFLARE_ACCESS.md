# Cloudflare Access SSH build notes

This fork adds "Cloudflare Access (cloudflared)" support to SSH profiles:
the sing-box `ssh` outbound is pointed at a local `cloudflared access tcp`
forwarder, replacing the desktop `ProxyCommand cloudflared access ssh`
flow.

## Prebuilt binary

`app/executableSo/arm64-v8a/libcloudflared-arm64-v8a.so` is cloudflared
(master, 2026-08-24) cross-compiled with:

    CGO_ENABLED=0 GOOS=android GOARCH=arm64 go build -trimpath -ldflags "-s -w" \
        -o libcloudflared-arm64-v8a.so ./cmd/cloudflared

To rebuild or add other ABIs (armeabi-v7a needs cgo, so only
arm64-v8a/x86_64 are practical with CGO_ENABLED=0):

    git clone --depth 1 https://github.com/cloudflare/cloudflared.git
    cd cloudflared
    CGO_ENABLED=0 GOOS=android GOARCH=amd64 go build -trimpath -ldflags "-s -w" \
        -o ../app/executableSo/x86_64/libcloudflared-x86_64.so ./cmd/cloudflared

## libcore build dependencies

libcore/go.mod has local `replace` directives — sibling checkouts required
next to this repo:

    git clone https://github.com/MatsuriDayo/libneko.git ../libneko
    git clone https://github.com/MatsuriDayo/sing-box.git ../sing-box
    git -C ../sing-box checkout origin/1.12.x   # pinned to match go.mod
    # cloudflare-tls @ 76531efc (the d70792f4 pseudo-version was GC'd upstream)
    curl -L https://github.com/sagernet/cloudflare-tls/archive/76531efcfb5c71aaff3d1ebb287178f996f7ddb3.tar.gz | tar -xz
    mv cloudflare-tls-76531efc* ../cloudflare-tls

Then `./run lib core` (needs Go 1.23+, Android NDK, JDK 17 for gomobile).
