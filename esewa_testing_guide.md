# eSewa Intent Payment Integration Testing Guide

This guide outlines the steps to verify and test the eSewa Intent Payment flow within the EventConnect backend.

---

## 1. Prerequisites for Testing

### A. Expose Your Localhost to the Internet
Since eSewa needs to call your backend's callback endpoint (`/api/v1/payments/esewa/callback`), you must expose your localhost to the internet.
Use a tool like **ngrok**:
```bash
ngrok http 8080
```
Copy the forwarding HTTPS URL (e.g., `https://xxxx-xx-xx-xx-xx.ngrok-free.app`).

### B. Update Configuration
Open [application.properties](file:///c:/Users/diwak/OneDrive/Documents/Work Space/event-connect/src/main/resources/application.properties) and replace `YOUR_NGROK_URL` with your actual ngrok forwarding URL:
```properties
esewa.callback-url=https://xxxx-xx-xx-xx-xx.ngrok-free.app/api/v1/payments/esewa/callback
```
*Note: Keep `esewa.redirect-url` as `http://localhost:4200/payment/result` (this is the client redirect, which is handled locally in the browser/app).*

### C. Run the Spring Boot Server
Start your application using your IDE or Gradle:
```bash
./gradlew bootRun
```

---

## 2. API Endpoints Reference

### Step 1: Register an Attendee User
*   **Endpoint:** `POST /api/v1/auth/register`
*   **Headers:** `Content-Type: application/json`
*   **Body:**
    ```json
    {
      "firstName": "John",
      "lastName": "Doe",
      "email": "johndoe@test.com",
      "password": "Password123!",
      "roleRequest": "ATTENDEE"
    }
    ```
*   **Response:** Captures the registered user details and JWT Token.

### Step 2: Login and Get JWT Token
*   **Endpoint:** `POST /api/v1/auth/login`
*   **Headers:** `Content-Type: application/json`
*   **Body:**
    ```json
    {
      "email": "johndoe@test.com",
      "password": "Password123!"
    }
    ```
*   **Response:** Copy the `"token"` value from the response payload. You will need it as `Bearer <token>` for all subsequent authenticated requests.

### Step 3: Create an Attendee Profile
*   **Endpoint:** `POST /api/v1/attendee-profiles`
*   **Headers:** 
    *   `Authorization: Bearer <your-jwt-token>`
*   **Body Type:** `form-data`
*   **Parts:**
    *   `data`: Text (JSON string). **IMPORTANT:** Set the Content-Type column for this field in Postman to `application/json` (by checking "Show Content-Type" under three dots key setting).
        ```json
        {
          "userId": 1, 
          "gender": "MALE",
          "currentAddress": "Kathmandu, Nepal",
          "emergencyContactName": "Jane Doe",
          "emergencyContactPhone": "9812345678"
        }
        ```
    *   `profileImage`: File. Select a valid photo/image from your machine (`.jpg`, `.png`, etc.).

---

## 3. Step-by-Step Payment Flow Testing

Make sure to authenticate your requests as an `ATTENDEE` where required.

### Step A: Create a Booking
*   **Endpoint:** `POST /api/v1/bookings`
*   **Headers:**
    *   `Content-Type: application/json`
    *   `Authorization: Bearer <attendee-jwt-token>`
*   **Body:**
    ```json
    {
      "eventId": 1,
      "attendeeId": 1,
      "quantity": 1,
      "currency": "NPR"
    }
    ```
*   **Output:** Note down the `bookingId` and the `totalAmount` from the response.

### Step B: Initiate eSewa Intent Payment
*   **Endpoint:** `POST /api/v1/payments/esewa/initiate`
*   **Headers:**
    *   `Content-Type: application/json`
    *   `Authorization: Bearer <attendee-jwt-token>`
*   **Request Body:**
    ```json
    {
      "bookingId": 1, 
      "provider": "ESEWA",
      "method": "WALLET"
    }
    ```
*   **Expected Response (201 Created):**
    ```json
    {
      "success": true,
      "payLoad": {
        "id": 12,
        "bookingId": 1,
        "transactionUuid": "txn-XXXXXXXXXXXXXXXXXXXX",
        "esewaBookingId": "VkQ=",
        "correlationId": "01KDJVQ3W2T1K9F1XE42P2ARPA",
        "deeplink": "https://rc-links.esewa.com.np/pay/VkQ=",
        "provider": "ESEWA",
        "method": "WALLET",
        "amount": 100.00,
        "paymentStatus": "BOOKED",
        "bookingStatus": "REQUESTED"
      }
    }
    ```
*   **Action:** Copy the `deeplink` URL and the `esewaBookingId`.

### Step C: Complete the Payment (Browser / Mobile)
1. Open the `deeplink` in a browser or test environment.
2. The page will redirect to the eSewa Sandbox checkout login.
3. Log in using the eSewa Sandbox User credentials:
    *   **Mobile Number:** `9806800001` or `9806800002`
    *   **MPIN:** `1122`
    *   **Verification Code:** `123456`
4. Complete the payment. Once completed:
    *   eSewa will trigger the callback POST to your ngrok URL.
    *   The browser will redirect back to your configured `redirectUrl`.

---

## 4. Verify Payment Status & Webhooks

### A. Automatic Callback Verification
Check your backend console logs. You should see logs like:
```text
Received eSewa callback. correlationId=01KDJVQ3W2T1K9F1XE42P2ARPA, status=SUCCESS
Payment SUCCESS via callback. paymentId=12, referenceCode=000DTSM
```
Check the database:
*   The `payments` record for this ID should have `payment_status = 'SUCCESS'`, `reference_code = '000DTSM'`, and `callback_received = true`.
*   The `bookings` record should be updated to `booking_status = 'CONFIRMED'`.
*   A new ticket should be issued and a PDF ticket email sent to the attendee.

### B. Manual Status Check (Fallback)
If the callback fails or you want to check the status manually:
*   **Endpoint:** `GET /api/v1/payments/esewa/status/{esewaBookingId}`
*   **Headers:**
    *   `Authorization: Bearer <jwt-token>`
*   **Expected Response:** Returns updated payment details after querying eSewa.

### C. Cancel Booking Payment (Optional)
If a payment is booked but not completed, you can cancel it:
*   **Endpoint:** `POST /api/v1/payments/esewa/cancel/{esewaBookingId}`
*   **Headers:**
    *   `Authorization: Bearer <attendee-jwt-token>`
*   **Expected Response (200 OK):**
    ```json
    {
      "success": true,
      "payLoad": {
        "esewaBookingId": "VkQ=",
        "paymentStatus": "CANCELED",
        "bookingStatus": "CANCELLED"
      }
    }
    ```
