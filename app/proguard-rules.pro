# ===================================================================
# Lumo Data Models (Gson Reflection Protection)
# ===================================================================
-keep class com.tanmay.lumo.data.model.** {
    <fields>;
    <init>(...);
}

# ===================================================================
# Socket.IO Engine.IO Transports
# ===================================================================
-keep class io.socket.engineio.client.transports.** { <init>(...); }
