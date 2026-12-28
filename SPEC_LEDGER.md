# CEN J/XFS Specification Ledger (Gaps, Ambiguities & Assumptions)

This ledger tracks every gap, ambiguity, interface discrepancy, and intentional implementation assumption encountered while implementing **CEN Workshop Agreement (CWA) 16008** (J/XFS for the Java Platform) in this reference repository.

Contributors and users referencing this codebase should consult this ledger to understand where the current implementation makes pragmatic decisions, diverges from early scaffolding, or requires verification against the published CEN CWA 16008 documents.

## Status Key
- **Open — Needs Spec Verification**: Requires checking the official CEN CWA 16008 PDF / Java interface appendix.
- **Open — Deferred Scope**: Known standard behavior intentionally deferred to a future milestone.
- **Resolved — Convention**: Design decision adopted for this reference implementation where the standard is silent or implementation-defined.

---

## Base Architecture (CWA 16008-1)

### LEDGER-001: Missing Status-Selector Overload on `IJxfsBaseService`
- **Status**: Open — Needs Spec Verification
- **Area**: `com.jxfs.control.IJxfsBaseControl#getStatus(List)` vs. `com.jxfs.service.IJxfsBaseService`
- **Gap / Ambiguity**:
  `IJxfsBaseControl` defines both `JxfsStatus getStatus()` (deprecated in favor of selectors) and `Map getStatus(List list)` (introduced in newer J/XFS releases), whereas `IJxfsBaseService` currently only defines `JxfsStatus getStatus(int control_id)`.
- **Current Assumption / Behavior**:
  `AbstractJxfsBaseControl.getStatus(List)` validates control registration (`JXFS_E_UNREGISTERED`) and throws `JXFS_E_NOT_SUPPORTED`.
- **Action Needed**:
  Verify the exact `IJxfsBaseService` selector signature and generic types against CWA 16008-1, add the service-layer method, and wire delegation.

---

### LEDGER-002: Cross-Package Visibility of `JxfsEvent.setSource(Object)` & Broadcast Isolation
- **Status**: Resolved — Convention
- **Area**: `com.jxfs.events.JxfsEvent`, `com.jxfs.control.AbstractJxfsBaseControl`, `com.jxfs.service.AbstractJxfsBaseService`
- **Gap / Ambiguity**:
  Per CWA 16008-1, a Device Service constructs events with itself as `source`, and each Device Control must replace `source` with the Device Control instance before dispatching the event to application listeners. In the existing codebase, `JxfsEvent.setSource(Object)` was package-private inside `com.jxfs.events`, preventing `AbstractJxfsBaseControl` (`com.jxfs.control`) from updating the source. Furthermore, mutating a single shared `JxfsStatusEvent` across multiple registered controls would introduce a concurrency race on `source`.
- **Current Assumption / Behavior**:
  1. Widened `JxfsEvent.setSource(Object)` to `public`.
  2. `AbstractJxfsBaseService.broadcastStatus(int, JxfsType)` constructs a distinct `JxfsStatusEvent` (with a copied `details` payload) for each registered Device Control so each control can safely set `source = this`.

---

### LEDGER-003: Method Name Capitalization Mismatch (`isInterDependentDevice` vs. `isInterdependentDevice`)
- **Status**: Open — Needs Spec Verification
- **Area**: `com.jxfs.control.IJxfsBaseControl` vs. `com.jxfs.service.IJxfsBaseService`
- **Gap / Ambiguity**:
  `IJxfsBaseControl` declares `isInterDependentDevice()` (capital `D`), whereas `IJxfsBaseService` declares `isInterdependentDevice()` (lowercase `d`). Both interfaces declare `getInterDependentDevices()` (capital `D`).
- **Current Assumption / Behavior**:
  Both existing interface signatures were preserved for compatibility, with `AbstractJxfsBaseControl.isInterDependentDevice()` delegating to `service.isInterdependentDevice()`.
- **Action Needed**:
  Verify exact capitalization in the published CWA 16008-1 API appendix before freezing a 1.0 release.

---

### LEDGER-004: Base Class Naming Duplication (`AbstractJxfsBase*` vs. `JxfsBase*`)
- **Status**: Resolved — Convention
- **Area**: `com.jxfs.control.{AbstractJxfsBaseControl, JxfsBaseControl}` and `com.jxfs.service.{AbstractJxfsBaseService, JxfsBaseService}`
- **Gap / Ambiguity**:
  CWA 16008 specifications refer to `JxfsBaseControl` as the base control class implementing `IJxfsBaseControl`. Earlier commits in this repository introduced both `AbstractJxfsBaseControl` and a duplicate `JxfsBaseControl`, as well as both `AbstractJxfsBaseService` and an unimplemented `JxfsBaseService` (extended by `AJxfsAlarmService`).
- **Current Assumption / Behavior**:
  - `AbstractJxfsBaseControl` holds the full base control implementation (`implements IJxfsBaseControl, IJxfsEventNotification`); `JxfsBaseControl` is a thin concrete subclass with a public no-arg constructor (used as the default control class by `JxfsDeviceManager`).
  - `AbstractJxfsBaseService` holds the full base service implementation (`implements IJxfsBaseService`); `JxfsBaseService` extends `AbstractJxfsBaseService` so legacy subclasses inherit the real implementation without duplication.

---

### LEDGER-005: Local Configuration Repository Schema (`jxfs.properties`)
- **Status**: Resolved — Convention
- **Area**: `com.jxfs.general.JxfsConfiguration`
- **Gap / Ambiguity**:
  CWA 16008-1 explicitly leaves the persistence format of the configuration repository out of scope (it may be a file, database, or directory service), defining only the runtime access model.
- **Current Assumption / Behavior**:
  This reference implementation uses a Java `.properties` file (`jxfs.properties`) with the following keys per logical device:
  - `device.<logicalName>.type=<deviceType>` (required)
  - `device.<logicalName>.service=<FQCN implementing IJxfsBaseService>` (required)
  - `device.<logicalName>.control=<FQCN implementing IJxfsBaseControl>` (optional; defaults to `com.jxfs.control.JxfsBaseControl`)
  - `device.<logicalName>.description=<human-readable description>` (optional)
  - System property `jxfs.config.file=<path>` is supported for isolated testing alongside the existing `jxfs.test.mode` flag.

---

### LEDGER-006: Non-Blocking Single-Claimant `claim()` Semantics (No Claim Queue Yet)
- **Status**: Open — Deferred Scope
- **Area**: `com.jxfs.service.AbstractJxfsBaseService#claim` and `#release`
- **Gap / Ambiguity**:
  CWA 16008-1 defines three advanced claim behaviors:
  1. Waiting up to `timeout` ms (or `JXFS_FOREVER`) for pending asynchronous operations and prior claims to finish, granting waiting claims in FIFO order.
  2. Queuing operations from non-claiming Device Controls while another control holds a claim.
  3. Allowing multiple Device Controls within the same application to share a claim when they present the same non-null `tag`.
- **Current Assumption / Behavior**:
  `AbstractJxfsBaseService` validates initialization, registration, open state, and timeout (`>= 0` or `JXFS_FOREVER`), enforces `JXFS_E_CLAIMED` when the same control re-claims, and broadcasts `JXFS_S_CLAIMED` / `JXFS_S_RELEASED` status events. However, if a *different* control currently holds the claim, `claim(...)` immediately returns `false` without blocking or queuing, and shared-tag multi-control claims are not yet supported.
- **Action Needed**:
  Implement a service command/claim scheduler when multi-control concurrent device operations are added.

---

### LEDGER-007: Synchronous Execution of `open()` / `close()` with Asynchronous Event Dispatch
- **Status**: Open — Deferred Scope
- **Area**: `com.jxfs.service.AbstractJxfsBaseService#open` and `#close`
- **Gap / Ambiguity**:
  CWA 16008-1 specifies that `open()` and `close()` are asynchronous, returning an `identificationID` and delivering a `JxfsOperationCompleteEvent` (`JXFS_O_OPEN` / `JXFS_O_CLOSE`), and that commands issued after `open()` is invoked—even before the OC event arrives—may be queued internally by the Device Service.
- **Current Assumption / Behavior**:
  `AbstractJxfsBaseService.open()` and `close()` perform the state transition and `onOpen()` / `onClose()` hooks synchronously, generate a unique `identificationID`, and enqueue the `JxfsOperationCompleteEvent` onto the requesting control's asynchronous dispatcher thread. No background command queue exists yet inside the service.
- **Action Needed**:
  Introduce an internal service command executor queue when implementing slow/blocking hardware I/O or `cancel(identificationID)`.

---

### LEDGER-008: `IJxfsBaseControl.getDeviceName()` vs. `JxfsDeviceInformation.getDeviceName()`
- **Status**: Open — Needs Spec Verification
- **Area**: `com.jxfs.control.AbstractJxfsBaseControl#getDeviceName`, `com.jxfs.general.JxfsDeviceInformation`
- **Gap / Ambiguity**:
  `JxfsDeviceInformation` stores both `localDeviceName` (e.g., `device1`) and `deviceName` (augmented as `device1@LocalWorkstation`). Meanwhile, `IJxfsBaseControl.getDeviceName()` documents that it returns "the logical name key given in the configuration repository."
- **Current Assumption / Behavior**:
  For local devices, `AbstractJxfsBaseControl.getDeviceName()` returns `deviceInformation.getLocalDeviceName()` (matching existing tests and repository keys).
- **Action Needed**:
  Confirm expected return format for remote devices once `JxfsRemoteDeviceInformation` and the communication layer are implemented.

---

### LEDGER-009: `JxfsDeviceManager` Control Instantiation, `stop()`, and `JXFS_LEVEL_*` Discovery
- **Status**: Resolved — Convention (with Deferred Remote Scope)
- **Area**: `com.jxfs.general.JxfsDeviceManager`
- **Gap / Ambiguity**:
  Phase 1 MVP cached a single `JxfsMockDeviceControl` per logical name, deleted device configuration from `deviceInfoMap` on `stop()`, and returned identical results for all `JXFS_LEVEL_*` constants.
- **Current Assumption / Behavior** (aligned with CWA 16008-1):
  1. **One Service, Many Controls**: `JxfsDeviceManager` maintains at most one active `IJxfsBaseService` per logical device and creates a fresh `IJxfsBaseControl` bound via `registerService` on every `getDevice(...)` call.
  2. **`stop(logicalName)`**: Shuts down the active service (delivering `JXFS_S_SHUTDOWN` to all connected controls), notifies DM status listeners with `JXFS_S_SERVICE_STOPPED`, and shuts down tracked control dispatchers while **retaining** the device's configuration so `start(logicalName)` can restart it.
  3. **`JXFS_LEVEL_*`**: `JXFS_LEVEL_CONFIGURED` returns all configured local devices; `JXFS_LEVEL_ACTIVE` returns only devices with a running service. `JXFS_LEVEL_WORKSTATION` and `JXFS_LEVEL_ALL` currently return active local devices until multi-JVM / remote discovery (`JxfsServer`) is implemented.

---

### LEDGER-010: Unverified Constant Names and Numeric Values in `IJxfsConst`
- **Status**: Open — Needs Spec Verification
- **Area**: `com.jxfs.general.IJxfsConst` (lines 375–393)
- **Gap / Ambiguity**:
  Existing comments in `IJxfsConst` note several constants referenced in specification prose (`JXFS_E_CLOSE`, `JXFS_E_NOT_OPEN`, `JXFS_E_NO_EXIST`, `JXFS_S_CLOSED`, `JXFS_S_IDLE`, `JXFS_S_BUSY`, `JXFS_S_ERROR`) whose exact canonical names or numeric values were uncertain during initial transcription.
- **Current Assumption / Behavior**:
  Existing numeric values in `IJxfsConst` were preserved unchanged (covered by `IJxfsConstTest`). New code uses only canonical constants (`JXFS_E_CLOSED`, `JXFS_E_NOEXIST`, `JXFS_O_OPEN`, `JXFS_O_CLOSE`, `JXFS_S_CLAIMED`, `JXFS_S_RELEASED`, `JXFS_S_SHUTDOWN`, `JXFS_S_REMOTEFAILURE`, `JXFS_S_SERVICE_STARTED`, `JXFS_S_SERVICE_STOPPED`).
- **Action Needed**:
  Audit `IJxfsConst` constants against the official CWA 16008-1 constant table.

---

### LEDGER-011: Intentionally Deferred Base Architecture Subsystems
- **Status**: Open — Deferred Scope
- **Area**: Multiple (`JxfsServer`, `JxfsRemoteDeviceInformation`, `IJxfsComplexDeviceService`, firmware, `cancel`, `initialize`)
- **Deferred Items**:
  - **Remote / Communication Layer**: RMI transport, `JxfsServer`, `JxfsRemoteDeviceInformation`, and `JxfsDeviceManager.initialize(String)` server-list parsing.
  - **Complex / Interdependent Devices**: `IJxfsComplexDeviceService` sub-component routing and `isInterdependentDevice()` / `getInterDependentDevices()` population.
  - **Operation Cancellation**: Tracking in-flight asynchronous tasks by `identificationID` in `AbstractJxfsBaseService.cancel(...)`.
  - **Firmware Management**: Repository firmware byte loading in `JxfsDeviceInformation.getFirmware()` and async `updateFirmware()` execution.

---

## Magnetic Stripe Device (CWA 14923-3 / CWA 16008-3)

### LEDGER-012: MSD Constant Interface Name and Exact Numeric Offsets (`IJxfsMSDConst`)
- **Status**: Open — Needs Spec Verification
- **Area**: `com.jxfs.control.msd.IJxfsMSDConst`
- **Gap / Ambiguity**:
  CWA 14923-3 Section 2.4 refers to the MSD constants interface as `JxfsMSDConst`, while other packages in this repository consistently use the `IJxfs*Const` naming pattern (`IJxfsConst`, `IJxfsPINKeypadConst`, `IJxfsScnConst`). In addition, exact numeric offsets relative to `IJxfsConst.JXFS_MSD_OFFSET` (`4000`) for `JXFS_O_MSD_*`, `JXFS_S_MSD_*`, `JXFS_I_MSD_*`, `JXFS_E_MSD_*`, and per-track read status values need confirmation against the CWA 16008-3 Section 6 constant tables.
- **Current Assumption / Behavior**:
  Created `IJxfsMSDConst` with unique, non-overlapping constants offset from `IJxfsConst.JXFS_MSD_OFFSET` (`4000`) and bitmask flags `JXFS_MSD_TYPE_SWIPE = 1`, `JXFS_MSD_TYPE_DIP = 2`, `JXFS_MSD_TYPE_MOTOR = 4`.
- **Action Needed**:
  Verify exact numeric values and interface naming against the published CWA 16008-3 Section 6 appendix.

---

### LEDGER-013: Deferred `IJxfsMotorizedCard` & `IJxfsMSDSecure` Implementation and `JxfsId` Return-Type Discrepancy
- **Status**: Open — Needs Spec Verification & Deferred Scope
- **Area**: `com.jxfs.control.msd.JxfsMagStripe`, `com.jxfs.control.msd.IJxfsMSDSecure`, `com.jxfs.control.IJxfsMotorizedCard`
- **Gap / Ambiguity**:
  CWA 14923-3 Section 2.3 depicts `JxfsMagStripe` implementing both `IJxfsMagStripeControl` and `IJxfsMSDSecure` (which extends `IJxfsMotorizedCard`). However, the existing `IJxfsMSDSecure.java` in this repository declares `JxfsId readData(...)` and `JxfsId readWMtrack(...)`, whereas `IJxfsMagStripeControl` and `IJxfsMotorizedCard` return primitive `int` `identificationID` values.
- **Current Assumption / Behavior**:
  `JxfsMagStripe` currently implements `IJxfsMagStripeControl` (core swipe/dip read and write operations). Motorized card manipulation (`ejectCard`, `retainCard`, retain bin counters) and secure module / watermark operations (`IJxfsMSDSecure`, `IJxfsMSDSecureService`) are deferred until the `JxfsId` vs. `int` return-type discrepancy is verified against CWA 16008-3.

---

### LEDGER-014: Non-Blocking No-Media Behavior & `JXFS_E_CLAIMED` on MSD I/O
- **Status**: Open — Deferred Scope
- **Area**: `com.jxfs.service.AbstractJxfsMagStripeService`, `SampleVendor.VirtualMagStripeService`
- **Gap / Ambiguity**:
  Per CWA 14923-3 Section 4.3.3, when `readData()` or `writeData()` is invoked with no media inserted, a Device Service emits an intermediate event (`JXFS_I_MSD_NO_MEDIA_PRESENT`) and waits asynchronously until media is inserted (`JXFS_I_MSD_MEDIA_INSERTED`) or the operation is cancelled via `cancel(identificationID)`. Additionally, CWA 14923-3 removed `JXFS_E_CLAIMED` from `readData`/`writeData` under the assumption that operations from non-claiming controls are queued until `release()`.
- **Current Assumption / Behavior**:
  Consistent with `LEDGER-006` and `LEDGER-007` (no internal service command queue yet):
  1. `VirtualMagStripeService` evaluates card presence immediately and emits `JXFS_E_MSD_NOMEDIA` in the `JxfsOperationCompleteEvent` if no card is inserted.
  2. `AbstractJxfsMagStripeService` throws `JXFS_E_CLAIMED` immediately if a different control holds an active claim.
- **Action Needed**:
  Replace with an async wait-for-media and command queue mechanism when service-side scheduling and `cancel(identificationID)` are implemented.

---

### LEDGER-015: `JxfsMSDReadData` Accessors & Java 8 Generics on `writeData`
- **Status**: Open — Needs Spec Verification
- **Area**: `com.jxfs.control.msd.JxfsMSDReadData`, `com.jxfs.control.msd.IJxfsMagStripeControl#writeData`
- **Gap / Ambiguity**:
  CWA 14923-3 (published pre-Java 5) specifies `writeData(java.util.Vector wdata, boolean newCard)` with an unparameterized `Vector` containing `byte[]` elements (index `0` = track 1, `1` = track 2, `2` = track 3). Exact getter names on `JxfsMSDReadData` should also be cross-checked against CWA 16008-3 Section 5.3.
- **Current Assumption / Behavior**:
  Used `Vector<byte[]>` for Java 8 type safety (binary-compatible with raw `Vector`), validated `wdata.size() <= 3`, and exposed `getTrack1/2/3()`, `getTrack1/2/3Status()`, and `getTracksRead()` with defensive byte-array copies on `JxfsMSDReadData`.
