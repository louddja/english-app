# Crée le keystore de signature release (une seule fois) et copie son contenu base64 dans le presse-papiers.
# Le keystore reste HORS du dépôt. Garde-le précieusement (+ une copie de sauvegarde) :
# sans lui, plus aucune mise à jour de l'app ne pourra s'installer par-dessus l'ancienne.
param(
    [string]$Out = "$HOME\speakup-release.jks",
    [string]$Alias = "speakup",
    [string]$Jdk = "$HOME\.jdks\ms-21.0.10"
)

$keytool = Join-Path $Jdk "bin\keytool.exe"
if (-not (Test-Path $keytool)) { throw "keytool introuvable : $keytool (passe -Jdk <chemin du JDK>)" }
if (Test-Path $Out) { throw "$Out existe déjà : ne le remplace pas, réutilise-le." }

# keytool demande le mot de passe et ton nom de façon interactive.
& $keytool -genkeypair -v -keystore $Out -alias $Alias -keyalg RSA -keysize 2048 -validity 10000
if ($LASTEXITCODE -ne 0) { throw "keytool a échoué" }

[Convert]::ToBase64String([IO.File]::ReadAllBytes($Out)) | Set-Clipboard
Write-Host ""
Write-Host "Keystore créé : $Out"
Write-Host "Son contenu base64 est dans le presse-papiers -> secret GitHub KEYSTORE_BASE64."
Write-Host "Autres secrets : KEYSTORE_PASSWORD, KEY_ALIAS ($Alias), KEY_PASSWORD (même mot de passe si tu n'en as pas saisi d'autre)."
