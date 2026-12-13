pub mod db;
pub mod error;
pub mod ffi;
pub mod logic;
pub mod models;

pub use db::Database;
pub use error::{DbError, DbResult};
pub use models::*;

uniffi::setup_scaffolding!();
