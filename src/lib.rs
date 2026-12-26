//! Shared clock catalogue, selection rules and widget configuration.
pub const CATALOG: &str = include_str!("catalog.tsv");

fn themes() -> impl Iterator<Item = (&'static str, &'static str, usize)> {
    CATALOG.lines().map(|line| {
        let mut parts = line.split('\t');
        (
            parts.next().unwrap(),
            parts.next().unwrap(),
            parts.next().unwrap().parse().unwrap(),
        )
    })
}

pub fn matching(category: i32, query: &str, favorites: &str) -> Vec<i32> {
    let query = query.trim().to_lowercase();
    themes()
        .enumerate()
        .filter_map(|(index, (key, name, kind))| {
            let show = match category {
                0 => true,
                1..=3 => kind == category as usize - 1,
                4 => favorites.split(',').any(|id| id == key),
                _ => false,
            };
            (show && (key.contains(&query) || name.to_lowercase().contains(&query)))
                .then_some(index as i32)
        })
        .collect()
}

pub fn configuration(input: &str) -> String {
    let mut fields = input.split('|');
    let id = fields.next().unwrap_or_default();
    let key = themes()
        .find(|(k, _, _)| *k == id)
        .unwrap_or_else(|| themes().next().unwrap())
        .0;
    let bg = match fields.next() {
        Some(v @ ("0" | "1" | "2" | "3")) => v,
        _ => "0",
    };
    let time = if fields.next() == Some("12") {
        "12"
    } else {
        "24"
    };
    let show = match fields.next() {
        Some("1") => true,
        Some("0") => false,
        _ => matches!(key, "food" | "capoo-1" | "booru-mjg"),
    };
    format!("{key}|{bg}|{time}|{}", show as u8)
}

pub fn clock_text(minute: i32, twelve: bool) -> String {
    let minute = minute.rem_euclid(1440);
    let hour = minute / 60;
    let hour = if twelve { (hour + 11) % 12 + 1 } else { hour };
    format!("{hour:02}:{:02}", minute % 60)
}

pub fn next_minute(epoch_ms: i64) -> i64 {
    epoch_ms - epoch_ms.rem_euclid(60_000) + 60_000
}

#[cfg(target_os = "android")]
mod android {
    use super::*;
    use jni::{
        objects::{JClass, JString},
        sys::{jboolean, jint, jintArray, jlong, jstring},
        JNIEnv,
    };

    #[no_mangle]
    pub extern "system" fn Java_dev_paralyzed_moe_Engine_time(
        env: JNIEnv,
        _: JClass,
        minutes: jint,
        twelve: jboolean,
    ) -> jstring {
        env.new_string(clock_text(minutes, twelve != 0))
            .unwrap()
            .into_raw()
    }
    #[no_mangle]
    pub extern "system" fn Java_dev_paralyzed_moe_Engine_next(
        _: JNIEnv,
        _: JClass,
        now: jlong,
    ) -> jlong {
        next_minute(now)
    }

    #[no_mangle]
    pub extern "system" fn Java_dev_paralyzed_moe_Engine_catalog(
        env: JNIEnv,
        _: JClass,
    ) -> jstring {
        env.new_string(CATALOG).unwrap().into_raw()
    }
    #[no_mangle]
    pub extern "system" fn Java_dev_paralyzed_moe_Engine_select(
        mut env: JNIEnv,
        _: JClass,
        cat: jint,
        q: JString,
        f: JString,
    ) -> jintArray {
        let query: String = env.get_string(&q).unwrap().into();
        let favorites: String = env.get_string(&f).unwrap().into();
        let matches = matching(cat, &query, &favorites);
        let array = env.new_int_array(matches.len() as i32).unwrap();
        env.set_int_array_region(&array, 0, &matches).unwrap();
        array.into_raw()
    }
    #[no_mangle]
    pub extern "system" fn Java_dev_paralyzed_moe_Engine_config(
        mut env: JNIEnv,
        _: JClass,
        s: JString,
    ) -> jstring {
        let value: String = env.get_string(&s).unwrap().into();
        env.new_string(configuration(&value)).unwrap().into_raw()
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn clock_boundaries() {
        assert_eq!(clock_text(0, true), "12:00");
        assert_eq!(clock_text(720, true), "12:00");
        assert_eq!(clock_text(1439, true), "11:59");
        assert_eq!(clock_text(1440, false), "00:00");
        assert_eq!(clock_text(-1, false), "23:59");
        assert_eq!(next_minute(59_999), 60_000);
        assert_eq!(next_minute(60_000), 120_000);
    }
    #[test]
    fn catalog_integrity() {
        let unique: std::collections::HashSet<_> = themes().map(|(k, _, _)| k).collect();
        assert_eq!(unique.len(), themes().count());
        assert_eq!(unique.len(), 58);
        assert_eq!(
            (1..4).map(|i| matching(i, "", "").len()).sum::<usize>(),
            unique.len()
        );
    }
    #[test]
    fn search() {
        assert_eq!(matching(4, " MIku ", "asoul,miku"), [2]);
        assert!(matching(4, "", "asoul2").is_empty());
        assert_eq!(matching(0, "booru-hell", ""), [3]);
    }
    #[test]
    fn defaults() {
        assert_eq!(configuration("unknown|6|4|x"), "asoul|0|24|0");
        assert_eq!(configuration("food"), "food|0|24|1");
        assert_eq!(configuration("food|2|12|0"), "food|2|12|0");
    }
}
