fn main() {
    // Using proc-macro scaffolding (uniffi::setup_scaffolding!()).
    // Trigger rebuild if migrations change.
    println!("cargo:rerun-if-changed=../../migrations");
}
