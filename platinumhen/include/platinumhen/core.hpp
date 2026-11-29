#pragma once
#include <string>
namespace platinumhen {
struct FirmwareVersion { unsigned major{0}; unsigned minor{0}; unsigned patch{0}; };
enum class Compatibility { supported, unsupported, invalid };
// A version match is not exploit support and does not load code on a console.
Compatibility check_firmware(const FirmwareVersion& version) noexcept;
struct PluginDescriptor {
    std::string id, name, version, entrypoint;
    bool enabled{false};
};
enum class PluginValidation { valid, missing_id, missing_name, missing_version, missing_entrypoint, invalid_id };
PluginValidation validate_plugin(const PluginDescriptor& plugin) noexcept;
std::string to_string(Compatibility value);
std::string to_string(PluginValidation value);
} // namespace platinumhen
