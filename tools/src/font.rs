//! Small OpenType bitmap fonts: a single CBLC strike with CBDT format 17.
//! Each digit has the same advance, so the clock stays centred as time changes.
use image::{ImageFormat, RgbaImage};
use std::{collections::BTreeMap, io::Cursor};

fn word(v: u32) -> [u8; 4] {
    v.to_be_bytes()
}
fn shorts(values: &[i32]) -> Vec<u8> {
    values
        .iter()
        .flat_map(|v| (*v as u16).to_be_bytes())
        .collect()
}
fn checksum(data: &[u8]) -> u32 {
    data.chunks_exact(4).fold(0u32, |sum, b| {
        sum.wrapping_add(u32::from_be_bytes(b.try_into().unwrap()))
    })
}
fn package(tables: BTreeMap<&str, Vec<u8>>) -> Vec<u8> {
    let count = tables.len() as i32;
    let power = 1 << count.ilog2();
    let mut result = shorts(&[
        1,
        0,
        count,
        power * 16,
        count.ilog2() as i32,
        16 * (count - power),
    ]);
    let mut payload = Vec::new();
    let mut head = 0;
    for (name, mut data) in tables {
        let len = data.len();
        data.resize(len.next_multiple_of(4), 0);
        let offset = 12 + 16 * count as usize + payload.len();
        if name == "head" {
            head = offset;
        }
        result.extend(name.as_bytes());
        result.extend(word(checksum(&data)));
        result.extend(word(offset as u32));
        result.extend(word(len as u32));
        payload.extend(data);
    }
    result.extend(payload);
    let adjust = 0xB1B0AFBAu32.wrapping_sub(checksum(&result));
    result[head + 8..head + 12].copy_from_slice(&word(adjust));
    result
}

pub fn build(name: &str, glyphs: &[RgbaImage]) -> Vec<u8> {
    assert_eq!(glyphs.len(), 11);
    let mut tables = BTreeMap::new();
    let width = glyphs[0].width() as i32;
    let mut cbdt = word(0x30000).to_vec();
    let mut offsets = Vec::new();
    let mut hmtx = shorts(&[width * 10, 0]);
    for img in glyphs {
        let mut png = Cursor::new(Vec::new());
        img.write_to(&mut png, ImageFormat::Png).unwrap();
        let w = img.width() as u8;
        offsets.extend(word(cbdt.len() as u32 - 4));
        cbdt.extend([120, w, 0, 100, w]);
        cbdt.extend(word(png.position() as u32));
        cbdt.extend(png.into_inner());
        hmtx.extend(shorts(&[w as i32 * 10, 0]));
    }
    offsets.extend(word(cbdt.len() as u32 - 4));
    let mut cblc = shorts(&[3, 0, 0, 1, 0, 56, 0, 64, 0, 1, 0, 0]);
    cblc.extend([100, 236, width as u8, 1, 0, 0, 0, 0, 100, 236, 0, 0]);
    cblc.extend([0; 12]);
    cblc.extend(shorts(&[1, 11, 0x7878, 0x2001]));
    cblc.extend(shorts(&[1, 11, 0, 8, 1, 17, 0, 4]));
    cblc.extend(offsets);
    assert_eq!(cblc.len(), 120);
    tables.insert("CBLC", cblc);
    tables.insert("CBDT", cbdt);
    tables.insert("hmtx", hmtx);
    tables.insert(
        "head",
        shorts(&[
            1,
            0,
            1,
            0,
            0,
            0,
            0x5f0f,
            0x3cf5,
            3,
            1200,
            0,
            0,
            0xe100,
            0,
            0,
            0,
            0xe100,
            0,
            0,
            -200,
            width * 10,
            1000,
            0,
            8,
            2,
            0,
            0,
        ]),
    );
    tables.insert(
        "hhea",
        shorts(&[
            1,
            0,
            1000,
            -200,
            0,
            width * 10,
            0,
            0,
            width * 10,
            1,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            12,
        ]),
    );
    tables.insert("maxp", shorts(&[0, 0x5000, 12]));
    tables.insert(
        "post",
        shorts(&[3, 0, 0, 0, -75, 50, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0]),
    );
    let mut os = shorts(&[
        4,
        width * 10,
        400,
        5,
        0,
        780,
        720,
        0,
        90,
        780,
        720,
        0,
        420,
        60,
        340,
        0,
    ]);
    os.extend([0; 10]);
    os.extend(word(1));
    os.extend([0; 12]);
    os.extend(b"MOEC");
    os.extend(shorts(&[
        0xc0, 48, 0xff19, 1000, -200, 0, 1000, 200, 0, 1, 0, 0, 600, 1000, 0, 32, 1,
    ]));
    tables.insert("OS/2", os);
    let mut names = shorts(&[0, 4, 54]);
    let mut strings = Vec::new();
    for (id, s) in [(1, name), (2, "Regular"), (4, name), (6, name)] {
        let bytes: Vec<_> = s.encode_utf16().flat_map(u16::to_be_bytes).collect();
        names.extend(shorts(&[
            3,
            1,
            0x409,
            id,
            bytes.len() as i32,
            strings.len() as i32,
        ]));
        strings.extend(bytes);
    }
    names.extend(strings);
    tables.insert("name", names);
    // Android DateFormat may emit localised digits.
    let bases = [
        48, 0x660, 0x6f0, 0x7c0, 0x966, 0x9e6, 0xa66, 0xae6, 0xb66, 0xbe6, 0xc66, 0xce6, 0xd66,
        0xde6, 0xe50, 0xed0, 0xf20, 0x1040, 0x1090, 0x17e0, 0x1810, 0xff10,
    ];
    let mut cmap = shorts(&[
        0,
        1,
        3,
        10,
        0,
        12,
        12,
        0,
        0,
        16 + 12 * bases.len() as i32,
        0,
        0,
        0,
        bases.len() as i32,
    ]);
    for base in bases {
        cmap.extend(word(base));
        cmap.extend(word(base + if base == 48 { 10 } else { 9 }));
        cmap.extend(word(1));
    }
    tables.insert("cmap", cmap);
    package(tables)
}
