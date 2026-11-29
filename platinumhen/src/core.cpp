#include "platinumhen/core.hpp"
#include <algorithm>
#include <cctype>
namespace platinumhen {
namespace {
bool safe_id(const std::string& id) noexcept {
    if (id.empty() || id.size() > 48) return false;
    return std::all_of(id.begin(), id.end(), [](unsigned char c) {
        return std::islower(c) || std::isdigit(c) || c == '-' || c == '_';
    });
}
}
Compatibility check_firmware(const FirmwareVersion& v) noexcept {
    if (v.major == 0 || v.major > 99 || v.minor > 99 || v.patch > 99)
        return Compatibility::invalid;
    if (v.major == 14 && v.minor == 2 && v.patch == 0)
        return Compatibility::supported;
    return Compatibility::unsupported;
}
PluginValidation validate_plugin(const PluginDescriptor& p) noexcept {
    if (p.id.empty()) return PluginValidation::missing_id;
    if (!safe_id(p.id)) return PluginValidation::invalid_id;
    if (p.name.empty()) return PluginValidation::missing_name;
    if (p.version.empty()) return PluginValidation::missing_version;
    if (p.entrypoint.empty()) return PluginValidation::missing_entrypoint;
    return PluginValidation::valid;
}
std::string to_string(Compatibility v) {
    switch (v) {
        case Compatibility::supported: return "supported";
        case Compatibility::unsupported: return "unsupported";
        case Compatibility::invalid: return "invalid";
    }
    return "invalid";
}
std::string to_string(PluginValidation v) {
    switch (v) {
        case PluginValidation::valid: return "valid";
        case PluginValidation::missing_id: return "missing_id";
        case PluginValidation::missing_name: return "missing_name";
        case PluginValidation::missing_version: return "missing_version";
        case PluginValidation::missing_entrypoint: return "missing_entrypoint";
        case PluginValidation::invalid_id: return "invalid_id";
    }
    return "invalid_id";
}
} // namespace platinumhen
