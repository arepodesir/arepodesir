#import "prelude.typ": *

#let header(persona, config) = {
  let contact = persona.metadata.metadata

  if is-html {
    html.elem("header")[
      #html.elem("h1")[#contact.name.first #contact.name.last]
      #html.elem("p")[#config.metadata.profession (#DEVELOPER_TAG)]
      #html.elem("p")[
        #contact.location |
        #link("tel:" + contact.phone)[#contact.phone] |
        #link("mailto:" + contact.email)[#contact.email] |
        #link(contact.website)[#contact.website]
      ]
    ]
  } else {
    grid(
      columns: (1fr, auto),
      align: (left + horizon, right + horizon),
      [
        #set text(font: theme.font-primary, size: theme.name-size, weight: "bold", tracking: 0.4pt)
        #contact.name.first #contact.name.last
      ],
      [
        #set text(font: theme.font-secondary, size: 8.5pt, weight: "regular", fill: theme.muted-color)
        #config.metadata.profession
      ],
    )

    v(2pt)

    block(width: 100%)[
      #set text(font: theme.font-secondary, size: 6.5pt, fill: theme.muted-color)
      #contact.location
      #h(4pt) · #h(4pt)
      #link("tel:" + contact.phone)[#contact.phone]
      #h(4pt) · #h(4pt)
      #link("mailto:" + contact.email)[#contact.email]
      #h(4pt) · #h(4pt)
      #link(contact.website)[#contact.website]
    ]

    v(3pt)
    line(length: 100%, stroke: 0.8pt + theme.link-color)
  }
}

#let dot-rating(level, max: 5) = {
  let filled = "●"
  let empty = "○"
  box[
    #set text(fill: theme.link-color, size: 6pt)
    #for i in range(max) {
      if i < level { filled } else { empty }
      h(0.5pt)
    }
  ]
}

#let section-header(title) = {
  if is-html {
    html.elem("h2")[#title]
  } else {
    v(5pt)
    block(width: 100%, breakable: false)[
      #grid(
        columns: (auto, 1fr),
        column-gutter: 6pt,
        align: (left + horizon, horizon),
        [
          #set text(font: theme.font-tertiary, size: 6.8pt, weight: "bold", tracking: 0.9pt, fill: theme.text-color)
          #upper(title)
        ],
        [
          #line(length: 100%, stroke: 0.4pt + theme.divider-color)
        ],
      )
    ]
    v(2.5pt)
  }
}

#let highlight-box(content) = {
  box(
    fill: theme.accent-color,
    inset: (x: 3pt, y: 1pt),
    radius: 1.5pt,
  )[#set text(weight: "bold", size: 5.5pt); #content]
}

#let entry(
  title: "",
  subtitle: "",
  date: "",
  location: "",
  url: none,
  description: "",
) = {
  block(width: 100%, below: theme.spacing.tiny, breakable: false)[
    #grid(
      columns: (1fr, auto),
      align: (left, right),
      [
        #set text(font: theme.font-secondary, weight: "bold", size: 7.2pt)
        #title
      ],
      [
        #set text(font: theme.font-secondary, size: 6.2pt, fill: theme.muted-color)
        #date
        #if location != "" [ · #location]
      ],
    )
    #if subtitle != "" or url != none [
      #v(0.8pt)
      #set text(font: theme.font-secondary, size: 6.3pt)
      #subtitle
      #if url != none [
        #h(3pt)
        #link(url)[#set text(size: 5.6pt); #url]
      ]
    ]
    #if description != "" [
      #v(1.2pt)
      #set text(font: theme.font-secondary, size: 6.2pt, fill: theme.muted-color)
      #set par(leading: 0.68em)
      #description
    ]
  ]
}

#let writing-entry(
  title: "",
  kind: "",
  date: "",
  publication: "",
  summary: "",
  url: none,
) = {
  block(
    width: 100%,
    below: theme.spacing.tiny,
    inset: (left: 5pt, y: 1.5pt),
    stroke: (left: 1.2pt + theme.link-color),
    breakable: false,
  )[
    #grid(
      columns: (1fr, auto),
      align: (left, right),
      [
        #set text(font: theme.font-secondary, weight: "bold", size: 6.8pt)
        #title
        #if kind != "" [ #h(3pt) #highlight-box(kind)]
      ],
      [
        #set text(font: theme.font-secondary, size: 5.8pt, fill: theme.muted-color)
        #publication #if date != "" [ · #date]
      ],
    )
    #if summary != "" [
      #v(1pt)
      #set text(font: theme.font-secondary, size: 5.8pt, fill: theme.muted-color)
      #summary
      #if url != none [ #h(3pt) #link(url)[#set text(size: 5.5pt); #url]]
    ]
  ]
}

#let poem-entry(
  title: "",
  form: "",
  year: "",
  theme-label: "",
  excerpt: "",
  url: none,
) = {
  block(
    width: 100%,
    below: theme.spacing.tiny,
    inset: (left: 5pt, y: 1.5pt),
    stroke: (left: 1.2pt + theme.link-color),
    breakable: false,
  )[
    #grid(
      columns: (1fr, auto),
      align: (left, right),
      [
        #set text(font: theme.font-secondary, weight: "bold", size: 6.5pt)
        #title
      ],
      [
        #set text(font: theme.font-secondary, size: 5.5pt, fill: theme.muted-color)
        #form · #year
      ],
    )
    #if excerpt != "" [
      #v(1pt)
      #set text(font: theme.font-secondary, size: 5.8pt, style: "italic", fill: theme.text-color)
      “#excerpt”
    ]
    #if theme-label != "" [
      #v(1pt)
      #set text(font: theme.font-secondary, size: 5.2pt, fill: theme.muted-color)
      Theme: #theme-label
      #if url != none [ · #link(url)[#url]]
    ]
  ]
}

#let score-entry(
  title: "",
  key-sig: "",
  voicing: "",
  year: "",
  note: "",
  url: none,
) = {
  block(
    width: 100%,
    below: theme.spacing.tiny,
    inset: (left: 5pt, y: 1.5pt),
    stroke: (left: 1.2pt + theme.link-color),
    breakable: false,
  )[
    #grid(
      columns: (1fr, auto),
      align: (left, right),
      [
        #set text(font: theme.font-secondary, weight: "bold", size: 6.3pt)
        #if url != none { link(url)[#title] } else { title }
      ],
      [
        #set text(font: theme.font-secondary, size: 5.3pt, fill: theme.muted-color)
        #year
      ],
    )
    #v(0.5pt)
    #set text(font: theme.font-secondary, size: 5.4pt, fill: theme.muted-color)
    #key-sig · #voicing
    #if note != "" [
      #v(0.5pt)
      #set text(font: theme.font-secondary, size: 5.3pt, style: "italic", fill: theme.text-color)
      #note
    ]
  ]
}

#let education-entry(
  institution: "",
  degree: "",
  area: "",
  status: "",
  date: "",
  location: "",
) = {
  block(width: 100%, below: theme.spacing.tiny, breakable: false)[
    #grid(
      columns: (1fr, auto),
      align: (left, right),
      [
        #set text(font: theme.font-secondary, weight: "bold", size: 6.5pt)
        #institution
      ],
      [
        #set text(font: theme.font-secondary, size: 5.8pt, fill: theme.muted-color)
        #date
      ],
    )
    #set text(font: theme.font-secondary, size: 5.8pt, fill: theme.muted-color)
    #degree — #area #h(1fr) #status
  ]
}

#let skill-entry(name, level, keywords) = {
  block(width: 100%, breakable: false)[
    #grid(
      columns: (1fr, auto),
      align: (left + horizon, right + horizon),
      [
        #set text(font: theme.font-secondary, weight: "bold", size: 6.2pt)
        #name
      ],
      [
        #dot-rating(level)
      ],
    )
    #v(0.5pt)
    #set text(font: theme.font-secondary, size: 5.2pt, fill: theme.muted-color)
    #keywords.join(" · ")
  ]
}

#let language-entry(name, level) = {
  block(width: 100%, breakable: false)[
    #grid(
      columns: (1fr, auto),
      align: (left + horizon, right + horizon),
      [
        #set text(font: theme.font-secondary, weight: "bold", size: 6.2pt)
        #name
      ],
      [
        #dot-rating(level)
      ],
    )
  ]
}

#let goal-entry(name, description, date, location) = {
  block(width: 100%, breakable: false)[
    #set text(font: theme.font-secondary, size: 5.8pt)
    #text(weight: "bold")[#name] #h(1fr) #text(fill: theme.muted-color)[#date]
    #linebreak()
    #text(fill: theme.muted-color)[#description #h(1fr) #location]
  ]
}

#let profile-icon(network) = {
  let icons = (
    "Github": "GH",
    "Linkedin": "IN",
    "Instagram": "IG",
    "Devto": "DEV",
    "Upwork": "UP",
  )
  set text(font: theme.font-secondary, size: 5.5pt, weight: "bold")
  box(
    fill: theme.surface-color,
    stroke: 0.4pt + theme.divider-color,
    inset: (x: 2.5pt, y: 1pt),
    radius: 1.5pt,
  )[#icons.at(network, default: "•")]
}
