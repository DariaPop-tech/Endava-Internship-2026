# Password Reset Testing Package

**Feature:** Password reset for a learning portal  

## 1. Source requirements

| ID | Requirement from prompt | Plain-language interpretation |
|---|---|---|
| RST-01 | A learner requests a password reset. | There is a way to submit an email address and start the reset process. |
| RST-02 | Original policy: link expired 30 minutes after issue. Change request: reduce expiry to 15 minutes. | The active test target is 15 minutes after issue. The exact boundary is an assumption to confirm. |
| RST-03 | A reset link can be used once. | A successful password reset consumes the link; a second attempt with that same link must not reset the password again. |
| RST-04 | The request must not reveal whether an email is registered. | The request flow should give materially equivalent user-facing feedback for registered and unregistered addresses. |

## 2. Revised user story and acceptance criteria

### User story

As a learner who cannot sign in, I want to request a password reset using my email address, so that I can regain access without learning whether someone else has an account on the portal.

### Four acceptance criteria

| Criterion | Acceptance statement | Source / linked requirement |
|---|---|---|
| AC-01 — Neutral request response | Submitting a reset request displays the same approved neutral confirmation for a registered and an unregistered address. The response must not say or otherwise clearly signal whether an account exists. | RST-01, RST-04 |
| AC-02 — Delivery to registered address | When the submitted address belongs to a learner account, the system issues a reset link and sends it to that registered address. | RST-01 |
| AC-03 — 15-minute validity | A link is usable before 15 minutes have elapsed from issue and is rejected at or after 15 minutes, according to the confirmed boundary rule. | RST-02 (revised) |
| AC-04 — Single use | After a successful password change, the same reset link cannot change the password again. | RST-03 |

## 3. Assumptions and questions to clarify

### Working assumptions for this draft

| ID | Assumption used in the test cases | Why it matters / what to change if wrong |
|---|---|---|
| A-01 | The learner enters an email address on a reset-request page. | If the entry point differs, adapt the request steps while retaining RST-04 checks. |
| A-02 | For both registered and unregistered addresses, the page displays the same neutral confirmation, such as “If an account exists for that email, instructions will be sent.” | This is one practical way to satisfy RST-04. Confirm the exact approved copy. |
| A-03 | For a registered account, a valid reset link opens a page where the learner can enter and confirm a new password. | The prompt does not describe the reset screen. |
| A-04 | The 15-minute clock starts when the system issues the link, not when the email is delivered or opened. | Delivery delay must not extend or shorten token validity. Confirm the authoritative issue timestamp and timezone handling. |
| A-05 | At exactly 15 minutes after issue, the link is expired. A link is valid only while elapsed time is less than 15 minutes. | This makes the boundary test deterministic. The product owner must approve whether expiry is inclusive or exclusive. |
| A-06 | A link becomes “used” only after a successful password change. Merely opening the link or submitting an invalid form does not consume it. | If link opening consumes the token, change the relevant expected results and test the user experience. |
| A-07 | The new password must follow the portal’s existing password policy. | The password rules were not supplied; this package does not invent length or complexity requirements. |
| A-08 | An expired, malformed, or already-used link shows a safe, understandable error and offers a way to request another link. | Confirm wording and whether a new request is actually offered on that page. |
| A-09 | Creating a second reset request does not automatically invalidate the first link. | This is an unknown policy. Execute the related check only after the product owner confirms the expected behavior. |
| A-10 | Successful reset shows a confirmation and the new password can be used to sign in. | Session invalidation, notifications, and other post-reset actions are not specified and need confirmation. |
| A-11 | No rate limit, CAPTCHA, or account lock behavior is assumed by this package. | These are security/product controls that should be specified separately before testers assert them. |

### Questions for the product owner or developer

1. What exact neutral message should appear after every reset request? Should status code, page, and response timing also be equivalent for registered and unregistered addresses?
2. Is the expiry boundary inclusive? Which timestamp is authoritative, and what clock/timezone source is used?
3. Does requesting another reset link invalidate any link that was already issued?
4. Does opening a link consume it, or is it consumed only after a successful password change?
5. What are the current password rules, and how should password confirmation mismatch be handled?
6. After a successful reset, are existing sessions revoked? Is a notification email sent?
7. What should happen for blank, malformed, very long, or whitespace-padded email input?
8. Are rate limiting or CAPTCHA in scope? What behavior should QA verify if they are?
9. Which browsers, devices, and locales are officially supported?

## 4. Risk-focused test charter

### Mission

Check that a learner can request and complete a password reset, and that reset links follow the stated lifetime and one-use policy without exposing whether an email is registered.

### Scope

**In scope**

- Reset request form submission and user-facing confirmation.
- Registered versus unregistered email response comparison.
- Delivery and opening of a reset link in the controlled test environment.
- Link validity shortly before the revised 15-minute expiry, at the agreed boundary, and after expiry.
- Successful password change using a valid link.
- Reuse of a link after a successful reset.
- Basic invalid-link and form validation behavior, subject to the confirmed password policy.
- Sign-in using the new password as a post-reset smoke check.

**Out of scope unless separately specified**

- Production accounts, real learner data, or sending mail to external recipients.
- Password policy design, email deliverability SLAs, CAPTCHA, rate limiting, account lockout, session revocation, and security penetration testing.
- Load, performance, accessibility, localization, and broad browser certification beyond a small smoke check. These may be added when requirements and environments are available.

### Risks and priorities

| Risk | Priority | Reason |
|---|---|---|
| The request flow reveals account existence. | High | It contradicts an explicit privacy policy. |
| A link works after its allowed lifetime. | High | An expired credential recovery link could be misused. |
| A link succeeds more than once. | High | It violates the single-use rule. |
| A valid learner cannot complete a reset. | High | The learner may lose access to the portal. |
| A link expires too early due to clock or delivery handling. | Medium | A legitimate learner may be blocked from recovery. |
| Invalid input or link produces confusing feedback. | Medium | The learner may not know how to recover or request a new link. |

### Test environment and setup

- Use a QA or staging environment configured like the intended release.
- Create two controlled addresses: one registered test account and one address with no account. Use mailboxes controlled by the team or a test inbox tool.
- Record the account state and reset request issue time for each run. Do not copy real user details into test evidence.
- Keep test credentials in the approved password manager or test-data facility. Do not put passwords or live reset tokens in this Markdown file, tickets, screenshots, or shared chat.
- Use a supported browser and record its name/version, environment/build, date/time, and tester initials in the execution record.
- Where time-bound checks require it, use an approved QA clock control or a test hook. Do not change a shared server clock. If no safe clock control exists, coordinate the run and record actual elapsed time.

### Entry conditions

- The feature is deployed to QA/staging and the reset page is reachable.
- The registered test account can receive messages in the controlled test inbox.
- The approved current password policy and reset confirmation copy are available, or assumptions A-02 and A-07 are explicitly accepted for this run.
- Testers know how to capture issue and expiry times without exposing tokens.

### Exit conditions

- All high-priority cases have a result, and every failure has a defect or documented blocker.
- RST-01 through RST-04 each have at least one passing test, or a clear unresolved gap is reported.
- No open high-severity defect remains for account enumeration, link expiry, or link reuse.
- Assumptions that affect acceptance have been confirmed or recorded as release risks.

## 5. Example test data

| Label | Account state | Example value | Use |
|---|---|---|---|
| TD-01 | Registered test learner | `learner.reset.qa@example.test` | Request, receive, and complete reset. Replace with a team-controlled QA address if `.test` is not routable. |
| TD-02 | Unregistered controlled address | `not.registered.qa@example.test` | Compare request feedback with TD-01. Use a controlled inbox if delivery behavior needs observation. |
| TD-03 | Malformed email | `learner-reset-qa` | Basic input validation, after expected behavior is confirmed. |
| TD-04 | Blank input | Empty value | Required-field behavior. |
| TD-05 | Password test values | Values chosen to be valid/invalid under the existing portal policy | Do not put actual values in shared evidence. Record only labels such as “valid-password-set-A.” |
| TD-06 | Link state | Fresh, expired, used, malformed | Keep separate links per case; record a masked link identifier, never the token itself. |

`example.test` is a reserved example domain and may not receive mail. Use the organization’s designated test mailbox if email delivery must be exercised.


### Concrete examples (six)

| Example | Input / condition | Expected outcome | Check |
|---|---|---|---|
| EX-01 — Registered address | Request reset for TD-01. | Neutral confirmation is shown and a link is delivered to TD-01. | TC-01, TC-03 |
| EX-02 — Unregistered address | Request reset for TD-02. | Same neutral confirmation as EX-01; no account-status disclosure. | TC-02, TC-03 |
| EX-03 — Link at 14 minutes | Use a fresh registered-account link 14 minutes after issue. | Link remains valid and reset succeeds with a policy-compliant password. | TC-05 |
| EX-04 — Link at exactly 15 minutes | Use the link exactly 15 minutes after issue. | Link is expired under assumption A-05; password is unchanged. | TC-06 |
| EX-05 — Link after successful use | Complete reset, then submit the same link again. | Second reset is rejected; first new password remains active. | TC-08 |
| EX-06 — Malformed link | Open a malformed link in the QA environment. | Link is rejected without changing the password or exposing internal details. | TC-10 |

These are acceptance examples for discussion and test design. The expected outcomes that rely on assumptions must be confirmed before execution.

## 6. Manual test cases

**Priority:** P1 = must pass before release for this feature; P2 = useful supporting coverage. Cases marked “confirm A-09” depend on product-owner clarification.

### TC-01 — Request reset for a registered learner (P1)

**Requirement:** RST-01, RST-04  
**Preconditions:** TD-01 exists and its mailbox is accessible.

1. Open the reset-request page.
2. Enter TD-01 and submit once.
3. Note the confirmation shown and the time of submission.
4. Check the controlled inbox for the reset message.

**Expected:** The request is accepted and a neutral confirmation is shown. A reset message is delivered to TD-01. The message contains a reset link. Record the issue time if available through the approved QA tooling.

### TC-02 — Request reset for an unregistered address (P1)

**Requirement:** RST-04  
**Preconditions:** TD-02 is confirmed not to have an account; reset request page is available.

1. Submit TD-02 on the same page and under the same test conditions as TC-01.
2. Record the confirmation, visible page/route, and response timing using the same method as TC-01.
3. Check the controlled inbox only if the product specification says how unregistered requests are handled.

**Expected:** The user-facing response does not disclose that TD-02 is unregistered. Under A-02, the confirmation text and page are the same as TC-01. No reset link is sent for an unregistered address unless a confirmed policy says otherwise.

### TC-03 — Compare registered and unregistered request feedback (P1)

**Requirement:** RST-04  
**Preconditions:** TC-01 and TC-02 can be run in the same build and environment.

1. Run TC-01 and TC-02 back-to-back, using the same browser and network conditions.
2. Compare visible message text, page/route, and any obvious differences in behavior.
3. If timing is part of the approved requirement, repeat enough times under comparable conditions and compare the measurements with the agreed threshold.

**Expected:** There is no clear user-facing indication of which address is registered. Do not claim timing equivalence unless the team has defined a measurable threshold and approved a suitable method; ordinary manual timing is noisy.

### TC-04 — Complete reset with a fresh link (P1)

**Requirement:** RST-01, RST-02, RST-03  
**Preconditions:** TD-01 exists; a fresh reset link is available; chosen new password meets the confirmed policy.

1. Open the link soon after issue, while it is within the valid period.
2. Enter a valid new password and confirmation.
3. Submit the reset form.
4. Note the success confirmation without recording the password or token.
5. Sign in with the new password.

**Expected:** The link is accepted, the password is changed once, success feedback is shown, and the learner can sign in with the new password. Whether the old password still works or existing sessions are revoked requires a confirmed policy.

### TC-05 — Link remains usable shortly before expiry (P1)

**Requirement:** RST-02  
**Preconditions:** QA clock/test hook or coordinated timing is available; a fresh link is issued and its issue time is known.

1. Start timing from the recorded issue time.
2. Open and submit the reset flow at approximately 14 minutes after issue.
3. Use a valid new password.

**Expected:** Under A-04 and A-05, the link is still valid at 14 minutes and the password reset succeeds.

### TC-06 — Link expires at the agreed 15-minute boundary (P1)

**Requirement:** RST-02  
**Preconditions:** Product owner has confirmed A-05; QA timing control is available.

1. Issue a fresh link and record the issue time.
2. Wait until exactly 15 minutes have elapsed, according to the agreed clock source.
3. Open the link and attempt to submit a valid new password.

**Expected:** Under A-05, the link is expired at exactly 15 minutes. The password is not changed. The learner receives safe, clear feedback and can request another link if that is the approved flow.

### TC-07 — Link is rejected after expiry (P1)

**Requirement:** RST-02  
**Preconditions:** A link is older than 15 minutes according to the agreed clock source.

1. Open the expired link.
2. Attempt to continue or submit the reset form if shown.
3. Sign in with the original password to confirm the expired attempt did not change it.

**Expected:** The expired link cannot change the password. The learner sees the approved expired-link message or recovery action. The existing password remains valid.

### TC-08 — Reuse link after a successful reset (P1)

**Requirement:** RST-03  
**Preconditions:** TC-04 completed successfully; same link is retained only in the controlled test environment.

1. Open the same reset link again in a new tab or session.
2. Attempt to submit another valid new password.
3. Sign in using the password set in TC-04.

**Expected:** The reused link is rejected and cannot change the password again. The password from the first successful reset remains active. Safe feedback explains that the link is no longer valid and points to the request flow if approved.

### TC-09 — Opening link or invalid form does not consume it (P2; confirm A-06)

**Requirement:** RST-03 (interpretation depends on A-06)  
**Preconditions:** Product owner confirms that only successful reset consumes a link.

1. Open a fresh link without submitting a reset.
2. Return to the link and submit a password that fails the confirmed policy, or submit mismatched confirmation values if supported.
3. Correct the form and submit a valid password.

**Expected:** Under A-06, the failed or incomplete attempt does not consume the link; the corrected valid submission succeeds once. If policy says opening consumes it, update this expected result before execution.

### TC-10 — Malformed or tampered link is rejected (P2)

**Requirement:** RST-02, RST-03  
**Preconditions:** A test link can be safely modified in the QA environment.

1. Use a copy of the test link and alter or remove part of its token/path.
2. Open the modified link.

**Expected:** The link is rejected, no password is changed, and the page does not display internal errors or sensitive token details. Do not test tokens belonging to anyone else.

### TC-11 — Required email input is validated (P2; confirm behavior)

**Requirement:** RST-01  
**Preconditions:** Reset-request page is available.

1. Submit the form with TD-04 (blank input).
2. Submit the form with TD-03 (malformed input).

**Expected:** The page provides the agreed validation feedback and does not crash. Confirm whether malformed input is rejected locally or receives the same generic response. Do not assert a specific message until it is approved.

### TC-12 — New reset request and earlier link (P2; confirm A-09)

**Requirement:** RST-02, RST-03  
**Preconditions:** Product owner confirms whether a new request invalidates earlier links.

1. Request a reset and retain link A.
2. Request a second reset and retain link B.
3. Try each link once using the documented safe test procedure.

**Expected:** Follow the confirmed policy: either link A remains valid until expiry/consumption, or link A is invalidated when link B is issued. Do not treat either outcome as a defect before policy is agreed.

### TC-13 — New password works and old password behavior follows policy (P1)

**Requirement:** RST-01  
**Preconditions:** Successful reset has been completed; post-reset sign-in rules are documented.

1. Sign in using the new password.
2. If the policy says the old password must stop working, attempt one sign-in with the old password.

**Expected:** New password works. Old-password and existing-session outcomes match the confirmed security policy. Do not lock the account by repeated attempts.

## 7. Gherkin examples

The examples below express acceptance behavior in a format that can later be automated. Bracketed text is a placeholder for approved product copy or test data.

```gherkin
Feature: Password reset for a learning portal

  Background:
    Given the learner portal is available in the QA environment

  @P1 @RST-01 @RST-04
  Scenario: Registered learner requests a reset without revealing account status
    Given a learner account exists for "registered test address"
    When the learner requests a password reset for that address
    Then the page shows the approved neutral confirmation
    And a reset message is sent to the registered test address

  @P1 @RST-04
  Scenario: Unregistered address receives neutral request feedback
    Given no learner account exists for "unregistered test address"
    When someone requests a password reset for that address
    Then the page shows the same approved neutral confirmation
    And the page does not say whether an account exists

  @P1 @RST-02
  Scenario: Link works before the 15-minute expiry
    Given a reset link was issued less than 15 minutes ago
    When the learner submits a password that meets the current password policy
    Then the password reset succeeds

  @P1 @RST-02
  Scenario: Link is expired at the agreed expiry boundary
    Given a reset link was issued 15 minutes ago
    When the learner attempts to use the link
    Then the password is not changed
    And the learner sees the approved expired-link guidance

  @P1 @RST-02
  Scenario: Link is expired after 15 minutes
    Given a reset link was issued more than 15 minutes ago
    When the learner attempts to use the link
    Then the password is not changed
    And the learner sees the approved expired-link guidance

  @P1 @RST-03
  Scenario: A successful reset link cannot be used a second time
    Given a reset link has already changed the learner's password successfully
    When the learner attempts to use the same link again
    Then the second reset is rejected
    And the password remains the value set by the first reset

  @P2 @RST-03 @assumption-A06
  Scenario: An invalid form attempt does not consume the link
    Given a reset link is valid and unused
    When the learner submits a password that does not meet the current policy
    Then the password is not changed
    And the learner can correct the form and submit a valid password using the same link
```

## 8. Editable traceability matrix



| Criterion / example | Linked requirement | Check(s) | Expected result summary | Run status | Build | Evidence / defect |
|---|---|---|---|---|---|---|
| AC-01 — neutral request response | RST-01, RST-04 | TC-01, TC-02, TC-03; Gherkin neutral-response scenarios | Registered and unregistered request feedback does not reveal account status. | Not Run | — | — |
| AC-02 — delivery to registered address | RST-01 | TC-01, TC-04; Gherkin registered-request scenario | Reset email reaches controlled registered mailbox. | Not Run | — | — |
| AC-03 — 15-minute validity | RST-02 revised | TC-05, TC-06, TC-07; Gherkin expiry scenarios | Valid before 15 minutes; expired at/after the agreed boundary. | Not Run | — | — |
| AC-04 — single use | RST-03 | TC-04, TC-08, TC-09; Gherkin reuse scenario | Successful reset consumes link; reuse cannot change password. | Not Run | — | — |
| EX-01 — registered address | AC-01, AC-02 | TC-01, TC-03 | Neutral confirmation and mail delivery. | Not Run | — | — |
| EX-02 — unregistered address | AC-01 | TC-02, TC-03 | Same neutral confirmation; no registration disclosure. | Not Run | — | — |
| EX-03 — link at 14 minutes | AC-03 | TC-05 | Link remains valid and reset succeeds. | Not Run | — | — |
| EX-04 — link at exactly 15 minutes | AC-03 | TC-06 | Link is rejected; password is unchanged. | Not Run | — | — |
| EX-05 — link after successful use | AC-04 | TC-08 | Reuse is rejected; first password remains active. | Not Run | — | — |
| EX-06 — malformed link | AC-03, AC-04 | TC-10 | Rejected safely; no password change or internal detail disclosure. | Not Run | — | — |


## 9. Change impact and rerun status

The requested policy change is **30 minutes → 15 minutes**. The test design below has been updated. No application build or QA environment was supplied, so none of the changed checks has actually been rerun; the execution status is **Not Run** until a suitable build is available.

| Affected artifact | What changed | Document status | Rerun / execution status |
|---|---|---|---|
| Revised story and AC-03 | Active expiry target changed from 30 to 15 minutes. | Updated | Not an execution check; implementation needs confirmation against the revised criterion. |
| Assumptions A-04 and A-05 | Issue-time clock and boundary now use 15 minutes. | Updated | Not Run — confirm boundary with product owner, then execute affected checks. |
| Test data / timing setup | Timing labels and fresh-link age need to support 14:59, 15:00, and after 15:00. | Updated in the examples and cases below. | Not Run — requires QA clock control or coordinated timing. |
| TC-05 — valid shortly before expiry | 29-minute check changed to 14-minute check. | Updated | Not Run — rerun against build implementing 15-minute expiry. |
| TC-06 — expiry boundary | 30-minute boundary changed to 15 minutes. | Updated | Not Run — rerun against build implementing 15-minute expiry. |
| TC-07 — expired link | Post-expiry check now means more than 15 minutes. | Updated | Not Run — rerun against build implementing 15-minute expiry. |
| Gherkin expiry scenarios | All time values changed from 30 to 15 minutes. | Updated | Not Run — rerun automated scenarios, if automated, against revised build. |
| Traceability matrix | AC-03 and expiry examples now link to the revised timing checks. | Updated | Status cells remain Not Run until execution evidence is recorded. |

