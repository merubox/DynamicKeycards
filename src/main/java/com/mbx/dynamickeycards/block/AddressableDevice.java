package com.mbx.dynamickeycards.block;

import java.util.UUID;

/**
 * A device with an identity in {@link DeviceIndex} - implemented by every block entity that
 * persists a device id, so {@link DeviceIndex#isDuplicate} can tell whether whatever stands at a
 * recorded position really is the device recorded there.
 */
public interface AddressableDevice {

    UUID getDeviceId();
}
