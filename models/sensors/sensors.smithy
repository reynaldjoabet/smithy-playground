$version: "2"

// A Smithy service over MQTT instead of HTTP, using smithy-mqtt-traits.
// Explained in docs/smithy/wire-protocols.md, "A Smithy protocol without HTTP: MQTT".
namespace example.sensors

use smithy.mqtt#mqttJson
use smithy.mqtt#publish
use smithy.mqtt#subscribe
use smithy.mqtt#topicLabel

@mqttJson
service Sensors {
    operations: [SetSamplingInterval, WatchReadings]
}

// Publishes a command to one device. Its topic differs from WatchReadings': operations that share a topic must
// share a payload, and a publish's payload (its input) can never equal a subscription's (its event stream).
@publish("sensors/{deviceId}/commands")
operation SetSamplingInterval {
    input := {
        @required
        @topicLabel
        deviceId: String

        @required
        seconds: Integer
    }
}

@subscribe("sensors/{deviceId}/readings")
operation WatchReadings {
    input := {
        @required
        @topicLabel
        deviceId: String
    }
    output := {
        readings: ReadingEvents
    }
}

@streaming
union ReadingEvents {
    reading: Reading
}

structure Reading {
    @required
    celsius: Double
}
