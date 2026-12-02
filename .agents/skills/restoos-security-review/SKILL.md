---
name: restoos-security-review
description: Enforce RestoOS Spring Security RBAC, single-customer session isolation, HMAC join codes, STOMP channel auth, and secret hygiene.
---

# RestoOS Security Review

## When to Use
Activate on any authentication, authorisation, QR/session, WebSocket/STOMP, upload, or webhook change.

## Mandatory Checks (`DOC/02-TECHNICAL-ARCHITECTURE/12` & `17`)
- **Staff RBAC:** Enforce `@PreAuthorize` / Spring Security URL rules server-side; individual staff accounts required.
- **Customer Session Isolation:** Permanent QR identifies table only. Join code is 15-min single-use, server-keyed `HMAC-SHA256(JOIN_CODE_PEPPER, sessionPublicId:code)`, max 5 attempts. One active `CustomerSession` per table (`HttpOnly`, `Secure`, `SameSite=Lax` cookie); block auto-takeover; staff recovery revokes prior credential.
- **STOMP & CSRF:** Enforce STOMP `ChannelInterceptor` on `CONNECT`/`SUBSCRIBE` (`/topic/session/{id}` isolated); keep CSRF enabled on browser routes (exempt only `/api/webhooks/razorpay` with HMAC check).
- **Secrets & Logs:** Never commit or log Razorpay secrets, `JOIN_CODE_PEPPER`, passwords, or PII.

