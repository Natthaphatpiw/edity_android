
# Credential Manager finds its Play services half by name
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
