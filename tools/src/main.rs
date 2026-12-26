mod font;
use image::{
    imageops::{self, FilterType},
    Rgba, RgbaImage,
};
use std::{fs, path::Path};

fn digits(root: &Path, id: &str) -> Vec<RgbaImage> {
    let images: Vec<_> = (0..10)
        .map(|n| {
            let path = root.join(id).join(n.to_string());
            let gif = path.with_extension("gif");
            let p = if gif.exists() {
                gif
            } else {
                path.with_extension("png")
            };
            image::open(p).unwrap().into_rgba8()
        })
        .collect();
    let max_w = images.iter().map(|i| i.width()).max().unwrap();
    let max_h = images.iter().map(|i| i.height()).max().unwrap();
    let scale = (116.0 / max_h as f32).min(200.0 / max_w as f32);
    let size = |n: u32| (n as f32 * scale).round() as u32;
    let cell = size(max_w) + 4;
    let mut glyphs = Vec::new();
    for img in images {
        let mut out = RgbaImage::new(cell, 120);
        let filter = if scale > 1.0 {
            FilterType::Nearest
        } else {
            FilterType::Lanczos3
        };
        let scaled = imageops::resize(&img, size(img.width()), size(img.height()), filter);
        imageops::overlay(
            &mut out,
            &scaled,
            ((cell - scaled.width()) / 2) as i64,
            (118 - scaled.height()) as i64,
        );
        glyphs.push(out);
    }
    let mut colon = RgbaImage::new(26, 120);
    for cy in [46i32, 74] {
        for (x, y, pixel) in colon.enumerate_pixels_mut() {
            let d = (x as i32 - 13).abs().max((y as i32 - cy).abs());
            if d <= 5 {
                *pixel = Rgba(if d < 4 {
                    [50, 37, 62, 255]
                } else {
                    [255, 245, 247, 255]
                })
            }
        }
    }
    glyphs.push(colon);
    glyphs
}

fn main() {
    let source = std::env::var_os("MOE_THEME_DIR").unwrap_or_else(|| "themes".into());
    let res = Path::new("app/build/clock/res");
    for dir in ["layout", "font", "drawable-nodpi"] {
        fs::create_dir_all(res.join(dir)).unwrap();
    }
    for line in moe::CATALOG.lines() {
        let id = line.split('\t').next().unwrap();
        let key = format!("moe_{}", id.replace('-', "_"));
        let glyphs = digits(Path::new(&source), id);
        if id == "asoul" {
            let mut x = 0;
            let mut sample = RgbaImage::new(glyphs[0].width() * 4 + 26, 120);
            for idx in [1, 2, 10, 3, 4] {
                imageops::overlay(&mut sample, &glyphs[idx], x, 0);
                x += glyphs[idx].width() as i64;
            }
            sample.save(res.join("drawable-nodpi/example.png")).unwrap();
        }
        let data = font::build(&key.replace('_', ""), &glyphs);
        fs::write(res.join(format!("font/{key}.ttf")), data).unwrap();
        fs::write(
            res.join(format!("layout/{key}.xml")),
            include_str!("../widget.xml.in").replace("THEME", &key),
        )
        .unwrap();
    }
    println!("Generated {} clocks", moe::CATALOG.lines().count());
}
