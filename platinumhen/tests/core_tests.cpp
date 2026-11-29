#include "platinumhen/core.hpp"
#include <cstdlib>
#include <iostream>
namespace {
void expect(bool ok, const char* message) {
    if (!ok) { std::cerr << "FAIL: " << message << '\n'; std::exit(1); }
}
}
int main() {
    using namespace platinumhen;
    expect(check_firmware({14,2,0}) == Compatibility::supported, "14.02 target");
    expect(check_firmware({14,0,0}) == Compatibility::unsupported, "14.00 excluded");
    expect(check_firmware({0,2,0}) == Compatibility::invalid, "invalid version");
    PluginDescriptor good{"sample-plugin","Sample Plugin","1.0.0","plugins/sample.js",true};
    expect(validate_plugin(good) == PluginValidation::valid, "valid plugin");
    PluginDescriptor unsafe{"../escape","Bad","1","bad.js",false};
    expect(validate_plugin(unsafe) == PluginValidation::invalid_id, "unsafe plugin ID");
    PluginDescriptor incomplete{"","No ID","1","entry.js",false};
    expect(validate_plugin(incomplete) == PluginValidation::missing_id, "missing ID");
    std::cout << "PlatinumHen core tests passed.\n";
}
