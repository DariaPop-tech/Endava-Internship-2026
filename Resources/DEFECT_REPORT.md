## Defect Report

**Defect ID:** DEF-001  
**Test ID:** USER-SETTINGS-001 (Phone Number Validation)  
**Severity:** Medium  
**Status:** Open

### Description
Valid phone-number formats that include an international country code or parentheses are rejected by the User Settings form.

### Steps to Reproduce
1. Sign in and navigate to User Settings.
2. Enter `+1 615-555-1212` in the phone number field.
3. Move focus away from the field.

### Expected Result
The phone number is accepted as valid, and the form can be submitted.

### Actual Result
The form displays “Phone number is not valid” and prevents submission. The validator accepts `615-555-1212` but rejects `+1 615-555-1212` and `(615) 555-1212`.

### Environment
- Application: RWA
- Browser / OS: Not verified; app UI was not launched
- Validation: Checked the phone-number regular expression in the source
- Date Found: 2026-11-03

### Root Cause (if identified)
The phone-number regular expression in `src/components/UserSettingsForm.tsx` uses doubled escapes in a regular-expression literal, causing its country-code and parenthesis alternatives not to match the tested formats.

### Resolution
Update the phone-number validation pattern to correctly accept supported international and parenthesized formats, then add tests for those cases.
