# Preço Fácil license generator

The generator signs a device request code with RSA/SHA-256. Supply the private
PKCS#8 key as Base64 through `PF_LICENSE_MASTER_SECRET`, or set
`PF_LICENSE_MASTER_SECRET_FILE` to an absolute path outside the repository.
The private key is never stored in the application or this repository. The
Android app verifies using the corresponding public X.509 key configured as
`PF_LICENSE_PUBLIC_KEY` at build time.

Run with JDK 17 and Gradle installed, using a protected key file outside the
workspace:

```powershell
$env:PF_LICENSE_MASTER_SECRET_FILE = 'C:\secure\preco-facil-license.pk8.b64'
gradle -p tools/license-generator run --args="--request-code PF1-91A2-BC34-D567-EF80 --customer Empresa --note REF-01"
```

`PF_LICENSE_MASTER_SECRET` is also supported for injection from a company
secret manager. Do not paste the private key directly into a shell command or
save it in a repository file.

The command prints the activation key, a successful generator-side parity
check, and the public key for the Android build. Set the printed
`verificationPublicKeyBase64` value as `PF_LICENSE_PUBLIC_KEY` when building
the APK. The optional customer and note are appended to the ignored local
`issued-licenses.csv`; they do not affect the request code or signature. Use
`--note` as a unique purchase reference to prevent issuing that purchase to a
different request code in the same local registry. Without a purchase
reference, one-purchase issuance still requires company-side manual control.

Run the core and generator tests with JDK 17 and Gradle:

```powershell
gradle :core:licensing:test
gradle -p tools/license-generator test
gradle :app:compileDebugKotlin :app:testDebugUnitTest
gradle :app:assembleDebug
```

The application fails closed (ReadOnly) if the public key is missing or
malformed. Do not commit the private key, `.env`, or the local issuance CSV.
