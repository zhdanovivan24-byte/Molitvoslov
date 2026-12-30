// Включённые пакеты молитв. Чтобы убрать пакет, удалите его строку (и файл data/<file>.json).
const PACKS_ENABLED = [
  { id: "p_comm", t: "Причастие", file: "pack-communion" },
  { id: "p_occ", t: "На разные случаи", file: "pack-occasions" },
  { id: "p_psal", t: "Псалтирь", file: "pack-psalter" },
  { id: "p_pasch", t: "Часы Пасхи", file: "pack-paschal" },
  { id: "p_dop", t: "Ещё молитвы", file: "pack-dop" },        // Ефрем Сирин, Оптинские старцы, о умножении любви, благодарственная
  { id: "p_aka", file: "pack-akathists", into: "akafisty" },   // ещё 11 акафистов и 6 ссылок на современные в группе «Акафисты»
  { id: "p_lives", file: "pack-lives", kind: "lives" }          // краткие жития в «Святых дня» и у икон
];
