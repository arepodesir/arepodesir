#import "templates.typ": (section-header, theme, poems, poem-entry, is-html)

#if poems.len() > 0 {
  section-header("Poems")
  if is-html {
    html.elem("ul")[
      #for p in poems {
        let href = p.at("url", default: none)
        html.elem("li")[
          #if href != none { strong[#link(href)[#p.title]] } else { strong[#p.title] }
          (#p.form, #p.year) — #emph[#p.excerpt]
        ]
      }
    ]
  } else {
    grid(
      columns: (1fr, 1fr, 1fr),
      column-gutter: theme.spacing.medium,
      row-gutter: theme.spacing.small,
      ..poems.map(p => poem-entry(
        title: p.title,
        form: p.form,
        year: p.year,
        theme-label: p.theme,
        excerpt: p.excerpt,
        url: p.at("url", default: none),
      ))
    )
  }
}
