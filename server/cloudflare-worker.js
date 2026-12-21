export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { headers: corsHeaders() });
    }
    if (request.method !== "POST") return json({ error: "POST required" }, 405);
    try {
      const authHeader = request.headers.get("Authorization") || "";
      const idToken = authHeader.startsWith("Bearer ") ? authHeader.slice(7) : "";
      if (!idToken) return json({ error: "Missing Firebase ID token" }, 401);

      const lookup = await fetch(
        `https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=${env.FIREBASE_WEB_API_KEY}`,
        {
          method: "POST",
          headers: { "content-type": "application/json" },
          body: JSON.stringify({ idToken })
        }
      );
      if (!lookup.ok) return json({ error: "Invalid Firebase session" }, 401);
      const authData = await lookup.json();
      const callerUid = authData.users?.[0]?.localId;
      if (!callerUid) return json({ error: "Unauthenticated" }, 401);

      const body = await request.json();
      const chatId = String(body.chatId || "");
      const messageId = String(body.messageId || "");
      if (!/^[A-Za-z0-9_-]{1,180}$/.test(chatId) || !/^[A-Za-z0-9_-]{1,180}$/.test(messageId)) {
        return json({ error: "Invalid chatId or messageId" }, 400);
      }

      const accessToken = await getGoogleAccessToken(env);
      const base = `https://firestore.googleapis.com/v1/projects/${env.FIREBASE_PROJECT_ID}/databases/(default)/documents`;
      const chatResponse = await fetch(`${base}/chats/${encodeURIComponent(chatId)}`, {
        headers: { Authorization: `Bearer ${accessToken}` }
      });
      if (!chatResponse.ok) return json({ error: "Chat not found" }, 404);
      const chat = await chatResponse.json();
      const members = chat.fields?.memberIds?.arrayValue?.values?.map(v => v.stringValue).filter(Boolean) || [];
      if (!members.includes(callerUid)) return json({ error: "Not a chat member" }, 403);

      const messageResponse = await fetch(`${base}/chats/${encodeURIComponent(chatId)}/messages/${encodeURIComponent(messageId)}`, {
        headers: { Authorization: `Bearer ${accessToken}` }
      });
      if (!messageResponse.ok) return json({ error: "Message not found" }, 404);
      const storedMessage = await messageResponse.json();
      if (storedMessage.fields?.senderId?.stringValue !== callerUid) {
        return json({ error: "Message sender mismatch" }, 403);
      }
      const text = String(storedMessage.fields?.text?.stringValue || "Новое сообщение").slice(0, 240);

      const recipients = members.filter(uid => uid !== callerUid);
      let sent = 0;
      for (const uid of recipients) {
        const userResponse = await fetch(`${base}/users/${encodeURIComponent(uid)}`, {
          headers: { Authorization: `Bearer ${accessToken}` }
        });
        if (!userResponse.ok) continue;
        const user = await userResponse.json();
        const tokens = user.fields?.fcmTokens?.arrayValue?.values?.map(v => v.stringValue).filter(Boolean) || [];
        for (const token of tokens) {
          const result = await fetch(
            `https://fcm.googleapis.com/v1/projects/${env.FIREBASE_PROJECT_ID}/messages:send`,
            {
              method: "POST",
              headers: {
                Authorization: `Bearer ${accessToken}`,
                "content-type": "application/json"
              },
              body: JSON.stringify({
                message: {
                  token,
                  notification: {
                    title: chat.fields?.title?.stringValue || "Новое сообщение Lunqio",
                    body: text
                  },
                  data: { chatId, senderUid: callerUid }
                }
              })
            }
          );
          if (result.ok) sent++;
        }
      }
      return json({ ok: true, sent });
    } catch (error) {
      return json({ error: error?.message || "Server error" }, 500);
    }
  }
};

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "POST, OPTIONS",
    "Access-Control-Allow-Headers": "Authorization, Content-Type"
  };
}
function json(value, status = 200) {
  return new Response(JSON.stringify(value), {
    status,
    headers: { "content-type": "application/json", ...corsHeaders() }
  });
}
function base64url(bytes) {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}
function pemToBytes(pem) {
  const clean = pem.replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g, "");
  const binary = atob(clean);
  return Uint8Array.from(binary, c => c.charCodeAt(0));
}
async function getGoogleAccessToken(env) {
  const account = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT_JSON);
  const now = Math.floor(Date.now() / 1000);
  const header = base64url(new TextEncoder().encode(JSON.stringify({ alg: "RS256", typ: "JWT" })));
  const claims = base64url(new TextEncoder().encode(JSON.stringify({
    iss: account.client_email,
    scope: "https://www.googleapis.com/auth/datastore https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600
  })));
  const unsigned = `${header}.${claims}`;
  const key = await crypto.subtle.importKey(
    "pkcs8",
    pemToBytes(account.private_key),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const signature = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(unsigned));
  const assertion = `${unsigned}.${base64url(new Uint8Array(signature))}`;
  const tokenResponse = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion
    })
  });
  if (!tokenResponse.ok) throw new Error("Google service-account authentication failed");
  const tokenData = await tokenResponse.json();
  return tokenData.access_token;
}
