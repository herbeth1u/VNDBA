# DTO nullability

Purpose: record, for every property of every DTO, what the official VNDB API documentation says about its nullability and what the Kotlin class declares, so that a mismatch is found by a test and not by a user.
Status: draft for 5.0.0, audited on 2026-12-21 (lot L3, step 10), last reviewed 2027-01-01

Source: the official documentation of the kana API, `https://api.vndb.org/kana`, read on 2026-12-21 (the page shows no version number; its latest change log entry is dated 2026-01-10). The rules that this document applies are `API-FLD-2` ([field sets](field-sets.md)) and `API-PIT-2` ([pitfalls](pitfalls.md)). The test `DtoNullabilityDocumentTest` of `:app` reads the table below: every property of every `@Serializable` class of a `remote` package, of `Dtos.kt` of `:support:vndbmodel` and of `VndbPage.kt` of `:support:vndbclient` must have a row, and no row may have the verdict `mismatch`.

## How the documentation says that a value is null
The documentation has no marker such as `string?` and no notation for the elements of an array. It says it in prose: "can be null", "possibly null", "usually null", "null if nobody voted", "or null". Every other property is described with a type and no mention of null. An array is written "Array of objects" or "Array of strings", and the elements of an array are never said to be null, except for `sex` and `gender` of a character, where the list of values contains `null`.

The column "official nullability" uses three words, and for an array a second part about the elements:

| Word | Meaning |
|---|---|
| `null allowed` | The documentation says that the value can be null |
| `not marked` | The documentation describes the property and does not say that it can be null |
| `doc silent` | The documentation does not describe the property (for example `GET /stats` has an example and no table of members) |
| `elements: not marked` | The documentation does not say that an element of the array can be null |
| `elements: null allowed` | The documentation lists `null` among the possible values of an element |

## The verdict
The verdict is `ok` when the declaration follows one of these rules, and `mismatch` otherwise.

| Rule | Official | Declared |
|---|---|---|
| R1 | `null allowed` | nullable, with a default of `null` (for a list that the decoder coerces, a `List` with a default of `emptyList()`, see below) |
| R2 | `not marked` | not nullable, or nullable with a default of `null` because the property can be absent from the response: a field set does not select every member (`API-FLD-2`, `API-PIT-6`), or the member is present only on request (`count`) |
| R3 | `doc silent` | nullable, with a default of `null` |
| R4 | `elements: not marked` | the element type is not nullable |
| R5 | `elements: null allowed` | the element type is nullable (`List<String?>`) |

`NetworkJson` sets `coerceInputValues = true` and `explicitNulls = false` ([`NetworkJson.kt`](../../core/network/src/main/kotlin/org/vndba/core/network/NetworkJson.kt)). An explicit `null` for a property that has a default decodes to that default, so a list with a default of `emptyList()` accepts a null value. A `null` element inside a list is not coerced: only the element type decides (R5).

## Corrections made by lot L3
| DTO | Property | Before | After | Why |
|---|---|---|---|---|
| `CharacterDto` | `sex` | `List<String> = emptyList()` | `List<String?> = emptyList()` | The documentation lists `null` among the values of `sex`, and `"sex":[null,"b"]` makes the decode fail (`API-PIT-2`) |
| `CharacterDto` | `gender` | `List<String> = emptyList()` | `List<String?> = emptyList()` | Same, `"gender":["m",null]` |

`VnCharacter.sex`, `VnCharacter.gender` and the two records of the cache follow the DTO. No other property was a mismatch.

## Table
Columns: DTO, property (the Kotlin name), JSON path (relative to the object that the endpoint returns, `[]` is an element of an array), official type, official nullability, declared type, verdict. The DTOs are grouped by endpoint.

### `GET /authinfo`
| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |
|---|---|---|---|---|---|---|
| `AuthInfoDto` | `id` | `id` | String | not marked | `String` | ok |
| `AuthInfoDto` | `username` | `username` | String | not marked | `String` | ok |
| `AuthInfoDto` | `permissions` | `permissions` | Array of strings | not marked; elements: not marked | `List<String> = emptyList()` | ok |

### `GET /stats`
The documentation gives an example response and no table of members.

| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |
|---|---|---|---|---|---|---|
| `StatsDto` | `vn` | `vn` | not described | doc silent | `Int? = null` | ok |
| `StatsDto` | `chars` | `chars` | not described | doc silent | `Int? = null` | ok |
| `StatsDto` | `producers` | `producers` | not described | doc silent | `Int? = null` | ok |
| `StatsDto` | `releases` | `releases` | not described | doc silent | `Int? = null` | ok |
| `StatsDto` | `staff` | `staff` | not described | doc silent | `Int? = null` | ok |
| `StatsDto` | `tags` | `tags` | not described | doc silent | `Int? = null` | ok |
| `StatsDto` | `traits` | `traits` | not described | doc silent | `Int? = null` | ok |

### The envelope of a query (`POST` endpoints)
| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |
|---|---|---|---|---|---|---|
| `VndbPage` | `results` | `results` | Array of objects | not marked; elements: not marked | `List<T> = emptyList()` | ok |
| `VndbPage` | `more` | `more` | Boolean | not marked | `Boolean = false` | ok |
| `VndbPage` | `count` | `count` | Integer, only present if the query asked for it | not marked | `Int? = null` | ok |

### Shared by several endpoints (`Dtos.kt` of `:support:vndbmodel`)
`image` of a VN, of a character and of a screenshot share one class. A field set fills the members that it selects and leaves the others absent, and the images of a character have no `thumbnail` (`API-PIT-6`), hence R2 on every member.

| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |
|---|---|---|---|---|---|---|
| `ImageDto` | `id` | `image.id` | String | not marked | `String? = null` | ok |
| `ImageDto` | `url` | `image.url` | String | not marked | `String? = null` | ok |
| `ImageDto` | `thumbnail` | `image.thumbnail` | String | not marked | `String? = null` | ok |
| `ImageDto` | `dims` | `image.dims` | Array of two integers | not marked; elements: not marked | `List<Int>? = null` | ok |
| `ImageDto` | `thumbnailDims` | `image.thumbnail_dims` | Array of two integers | not marked; elements: not marked | `List<Int>? = null` | ok |
| `ImageDto` | `sexual` | `image.sexual` | Number 0 to 2 | not marked | `Double? = null` | ok |
| `ImageDto` | `violence` | `image.violence` | Number 0 to 2 | not marked | `Double? = null` | ok |
| `ImageDto` | `votecount` | `image.votecount` | Integer | not marked | `Int? = null` | ok |
| `TitleDto` | `lang` | `titles[].lang` | String | not marked | `String` | ok |
| `TitleDto` | `title` | `titles[].title` | String | not marked | `String` | ok |
| `TitleDto` | `latin` | `titles[].latin` | String | null allowed | `String? = null` | ok |
| `TitleDto` | `official` | `titles[].official` | Boolean | not marked | `Boolean = false` | ok |
| `TitleDto` | `main` | `titles[].main` | Boolean | not marked | `Boolean = false` | ok |
| `ExtLinkDto` | `url` | `extlinks[].url` | String, URL | not marked | `String` | ok |
| `ExtLinkDto` | `label` | `extlinks[].label` | String | not marked | `String? = null` | ok |
| `ExtLinkDto` | `name` | `extlinks[].name` | Internal site identifier | not marked | `String? = null` | ok |
| `ExtLinkDto` | `id` | `extlinks[].id` | Remote identifier, a number or a string | not marked | `JsonPrimitive? = null` | ok |

### `GET /ulist_labels`
| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |
|---|---|---|---|---|---|---|
| `UlistLabelsDto` | `labels` | `labels` | Array of objects | not marked; elements: not marked | `List<UlistLabelDto> = emptyList()` | ok |
| `UlistLabelDto` | `id` | `labels[].id` | Integer | not marked | `Int` | ok |
| `UlistLabelDto` | `isPrivate` | `labels[].private` | Boolean | not marked | `Boolean = false` | ok |
| `UlistLabelDto` | `label` | `labels[].label` | String | not marked | `String` | ok |
| `UlistLabelDto` | `count` | `labels[].count` | Integer, present only with `fields=count` | not marked | `Int? = null` | ok |

### `POST /ulist`
`UlistEntryDto` is the entry of `LIST_CARD`. The `vn` object carries the fields of `POST /vn`.

| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |
|---|---|---|---|---|---|---|
| `UlistEntryDto` | `id` | `id` | VN identifier | not marked | `VnId` | ok |
| `UlistEntryDto` | `added` | `added` | Integer, unix timestamp | not marked | `Long` | ok |
| `UlistEntryDto` | `lastmod` | `lastmod` | Integer, unix timestamp | not marked | `Long` | ok |
| `UlistEntryDto` | `voted` | `voted` | Integer, unix timestamp | null allowed | `Long? = null` | ok |
| `UlistEntryDto` | `vote` | `vote` | Integer, 10 to 100 | null allowed | `Int? = null` | ok |
| `UlistEntryDto` | `notes` | `notes` | String | null allowed | `String? = null` | ok |
| `UlistEntryDto` | `labels` | `labels` | Array of objects | not marked; elements: not marked | `List<UlistEntryLabelDto> = emptyList()` | ok |
| `UlistEntryDto` | `vn` | `vn` | Object, visual novel info | not marked | `UlistVnDto` | ok |
| `UlistEntryLabelDto` | `id` | `labels[].id` | Integer | not marked | `Int` | ok |
| `UlistEntryLabelDto` | `label` | `labels[].label` | String | not marked | `String? = null` | ok |
| `UlistVnDto` | `title` | `vn.title` | String | not marked | `String` | ok |
| `UlistVnDto` | `alttitle` | `vn.alttitle` | String | null allowed | `String? = null` | ok |
| `UlistVnDto` | `titles` | `vn.titles` | Array of objects | not marked; elements: not marked | `List<TitleDto> = emptyList()` | ok |
| `UlistVnDto` | `olang` | `vn.olang` | String | not marked | `String? = null` | ok |
| `UlistVnDto` | `image` | `vn.image` | Object | null allowed | `ImageDto? = null` | ok |
| `UlistVnDto` | `released` | `vn.released` | Release date | null allowed | `String? = null` | ok |
| `UlistVnDto` | `length` | `vn.length` | Integer, 1 to 5 | null allowed | `Int? = null` | ok |
| `UlistVnDto` | `lengthMinutes` | `vn.length_minutes` | Integer | null allowed | `Int? = null` | ok |
| `UlistVnDto` | `lengthVotes` | `vn.length_votes` | Integer | not marked | `Int? = null` | ok |
| `UlistVnDto` | `rating` | `vn.rating` | Number, null if nobody voted | null allowed | `Double? = null` | ok |
| `UlistVnDto` | `votecount` | `vn.votecount` | Integer | not marked | `Int? = null` | ok |

### `POST /vn` for the cards of the rankings and of the search
| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |
|---|---|---|---|---|---|---|
| `VnCardDto` | `id` | `id` | VN identifier | not marked | `VnId` | ok |
| `VnCardDto` | `title` | `title` | String | not marked | `String` | ok |
| `VnCardDto` | `alttitle` | `alttitle` | String | null allowed | `String? = null` | ok |
| `VnCardDto` | `olang` | `olang` | String | not marked | `String? = null` | ok |
| `VnCardDto` | `image` | `image` | Object | null allowed | `ImageDto? = null` | ok |
| `VnCardDto` | `released` | `released` | Release date | null allowed | `String? = null` | ok |
| `VnCardDto` | `rating` | `rating` | Number, null if nobody voted | null allowed | `Double? = null` | ok |
| `VnCardDto` | `votecount` | `votecount` | Integer | not marked | `Int? = null` | ok |
| `VnCardDto` | `lengthMinutes` | `length_minutes` | Integer | null allowed | `Int? = null` | ok |
| `VnCardDto` | `length` | `length` | Integer, 1 to 5 | null allowed | `Int? = null` | ok |

### `POST /vn` for the details of one VN
The six parts of one VN are decoded from the one element of `results`. `VnDetailsDto` itself is not `@Serializable` and has no row.

| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |
|---|---|---|---|---|---|---|
| `VnSummaryDto` | `id` | `id` | VN identifier | not marked | `VnId` | ok |
| `VnSummaryDto` | `title` | `title` | String | not marked | `String` | ok |
| `VnSummaryDto` | `alttitle` | `alttitle` | String | null allowed | `String? = null` | ok |
| `VnSummaryDto` | `titles` | `titles` | Array of objects | not marked; elements: not marked | `List<TitleDto> = emptyList()` | ok |
| `VnSummaryDto` | `olang` | `olang` | String | not marked | `String? = null` | ok |
| `VnSummaryDto` | `aliases` | `aliases` | Array of strings | not marked; elements: not marked | `List<String> = emptyList()` | ok |
| `VnSummaryDto` | `description` | `description` | String | null allowed | `String? = null` | ok |
| `VnSummaryDto` | `image` | `image` | Object | null allowed | `ImageDto? = null` | ok |
| `VnSummaryDto` | `released` | `released` | Release date | null allowed | `String? = null` | ok |
| `VnSummaryDto` | `languages` | `languages` | Array of strings | not marked; elements: not marked | `List<String> = emptyList()` | ok |
| `VnSummaryDto` | `platforms` | `platforms` | Array of strings | not marked; elements: not marked | `List<String> = emptyList()` | ok |
| `VnSummaryDto` | `devstatus` | `devstatus` | Integer, 0 to 2 | not marked | `Int? = null` | ok |
| `VnSummaryDto` | `length` | `length` | Integer, 1 to 5 | null allowed | `Int? = null` | ok |
| `VnSummaryDto` | `lengthMinutes` | `length_minutes` | Integer | null allowed | `Int? = null` | ok |
| `VnSummaryDto` | `lengthVotes` | `length_votes` | Integer | not marked | `Int? = null` | ok |
| `VnSummaryDto` | `rating` | `rating` | Number, null if nobody voted | null allowed | `Double? = null` | ok |
| `VnSummaryDto` | `votecount` | `votecount` | Integer | not marked | `Int? = null` | ok |
| `VnSummaryDto` | `average` | `average` | Number, null if nobody voted | null allowed | `Double? = null` | ok |
| `VnSummaryDto` | `developers` | `developers` | Array of objects | not marked; elements: not marked | `List<DeveloperDto> = emptyList()` | ok |
| `DeveloperDto` | `id` | `developers[].id` | Producer identifier | not marked | `String` | ok |
| `DeveloperDto` | `name` | `developers[].name` | String | not marked | `String` | ok |
| `DeveloperDto` | `original` | `developers[].original` | String | null allowed | `String? = null` | ok |
| `DeveloperDto` | `type` | `developers[].type` | String | not marked | `String? = null` | ok |
| `VnTagsDto` | `tags` | `tags` | Array of objects | not marked; elements: not marked | `List<TagDto> = emptyList()` | ok |
| `TagDto` | `id` | `tags[].id` | Tag identifier | not marked | `String` | ok |
| `TagDto` | `name` | `tags[].name` | String | not marked | `String` | ok |
| `TagDto` | `rating` | `tags[].rating` | Number, 0 (exclusive) to 3 | not marked | `Double? = null` | ok |
| `TagDto` | `spoiler` | `tags[].spoiler` | Integer, 0 to 2 | not marked | `Int? = null` | ok |
| `TagDto` | `lie` | `tags[].lie` | Boolean | not marked | `Boolean? = null` | ok |
| `TagDto` | `category` | `tags[].category` | String | not marked | `String? = null` | ok |
| `VnScreenshotsDto` | `screenshots` | `screenshots` | Array of objects | not marked; elements: not marked | `List<ScreenshotDto> = emptyList()` | ok |
| `ScreenshotDto` | `id` | `screenshots[].id` | String | not marked | `String? = null` | ok |
| `ScreenshotDto` | `url` | `screenshots[].url` | String | not marked | `String? = null` | ok |
| `ScreenshotDto` | `thumbnail` | `screenshots[].thumbnail` | String | not marked | `String? = null` | ok |
| `ScreenshotDto` | `dims` | `screenshots[].dims` | Array of two integers | not marked; elements: not marked | `List<Int>? = null` | ok |
| `ScreenshotDto` | `thumbnailDims` | `screenshots[].thumbnail_dims` | Array of two integers | not marked; elements: not marked | `List<Int>? = null` | ok |
| `ScreenshotDto` | `sexual` | `screenshots[].sexual` | Number 0 to 2 | not marked | `Double? = null` | ok |
| `ScreenshotDto` | `violence` | `screenshots[].violence` | Number 0 to 2 | not marked | `Double? = null` | ok |
| `ScreenshotDto` | `votecount` | `screenshots[].votecount` | Integer | not marked | `Int? = null` | ok |
| `ScreenshotDto` | `release` | `screenshots[].release` | Release object | not marked | `ScreenshotReleaseDto? = null` | ok |
| `ScreenshotReleaseDto` | `id` | `screenshots[].release.id` | Release identifier | not marked | `ReleaseId` | ok |
| `ScreenshotReleaseDto` | `title` | `screenshots[].release.title` | String | not marked | `String? = null` | ok |
| `VnStaffDto` | `staff` | `staff` | Array of objects | not marked; elements: not marked | `List<StaffEntryDto> = emptyList()` | ok |
| `VnStaffDto` | `va` | `va` | Array of objects | not marked; elements: not marked | `List<VoiceActorDto> = emptyList()` | ok |
| `StaffEntryDto` | `id` | `staff[].id` | Staff identifier | not marked | `String` | ok |
| `StaffEntryDto` | `aid` | `staff[].aid` | Integer | not marked | `Int? = null` | ok |
| `StaffEntryDto` | `eid` | `staff[].eid` | Integer, null for the original version | null allowed | `Int? = null` | ok |
| `StaffEntryDto` | `name` | `staff[].name` | String | not marked | `String? = null` | ok |
| `StaffEntryDto` | `original` | `staff[].original` | String | null allowed | `String? = null` | ok |
| `StaffEntryDto` | `role` | `staff[].role` | String | not marked | `String? = null` | ok |
| `StaffEntryDto` | `note` | `staff[].note` | String | null allowed | `String? = null` | ok |
| `VoiceActorDto` | `note` | `va[].note` | String | null allowed | `String? = null` | ok |
| `VoiceActorDto` | `character` | `va[].character` | Object, character fields | not marked | `VoiceActorCharacterDto? = null` | ok |
| `VoiceActorDto` | `staff` | `va[].staff` | Object, staff fields | not marked | `VoiceActorStaffDto? = null` | ok |
| `VoiceActorCharacterDto` | `id` | `va[].character.id` | Character identifier | not marked | `CharacterId` | ok |
| `VoiceActorCharacterDto` | `name` | `va[].character.name` | String | not marked | `String? = null` | ok |
| `VoiceActorCharacterDto` | `original` | `va[].character.original` | String | null allowed | `String? = null` | ok |
| `VoiceActorCharacterDto` | `image` | `va[].character.image` | Object | null allowed | `ImageDto? = null` | ok |
| `VoiceActorStaffDto` | `id` | `va[].staff.id` | Staff identifier | not marked | `String` | ok |
| `VoiceActorStaffDto` | `aid` | `va[].staff.aid` | Integer | not marked | `Int? = null` | ok |
| `VoiceActorStaffDto` | `name` | `va[].staff.name` | String | not marked | `String? = null` | ok |
| `VoiceActorStaffDto` | `original` | `va[].staff.original` | String | null allowed | `String? = null` | ok |
| `VnRelationsDto` | `relations` | `relations` | Array of objects | not marked; elements: not marked | `List<RelationDto> = emptyList()` | ok |
| `RelationDto` | `id` | `relations[].id` | VN identifier | not marked | `VnId` | ok |
| `RelationDto` | `title` | `relations[].title` | String | not marked | `String` | ok |
| `RelationDto` | `alttitle` | `relations[].alttitle` | String | null allowed | `String? = null` | ok |
| `RelationDto` | `relation` | `relations[].relation` | String, relation type | not marked | `String` | ok |
| `RelationDto` | `relationOfficial` | `relations[].relation_official` | Boolean | not marked | `Boolean? = null` | ok |
| `RelationDto` | `released` | `relations[].released` | Release date | null allowed | `String? = null` | ok |
| `RelationDto` | `rating` | `relations[].rating` | Number, null if nobody voted | null allowed | `Double? = null` | ok |
| `RelationDto` | `olang` | `relations[].olang` | String | not marked | `String? = null` | ok |
| `RelationDto` | `devstatus` | `relations[].devstatus` | Integer, 0 to 2 | not marked | `Int? = null` | ok |
| `RelationDto` | `length` | `relations[].length` | Integer, 1 to 5 | null allowed | `Int? = null` | ok |
| `RelationDto` | `lengthMinutes` | `relations[].length_minutes` | Integer | null allowed | `Int? = null` | ok |
| `RelationDto` | `image` | `relations[].image` | Object | null allowed | `ImageDto? = null` | ok |
| `VnLinksDto` | `extlinks` | `extlinks` | Array of objects | not marked; elements: not marked | `List<ExtLinkDto> = emptyList()` | ok |
| `VnLinksDto` | `editions` | `editions` | Array of objects | not marked; elements: not marked | `List<EditionDto> = emptyList()` | ok |
| `EditionDto` | `eid` | `editions[].eid` | Integer | not marked | `Int` | ok |
| `EditionDto` | `lang` | `editions[].lang` | String | null allowed | `String? = null` | ok |
| `EditionDto` | `name` | `editions[].name` | String | not marked | `String` | ok |
| `EditionDto` | `official` | `editions[].official` | Boolean | not marked | `Boolean? = null` | ok |
| `LinkedVnDto` | `id` | `id` | VN identifier | not marked | `VnId` | ok |
| `LinkedVnDto` | `title` | `title` | String | not marked | `String` | ok |
| `LinkedVnDto` | `alttitle` | `alttitle` | String | null allowed | `String? = null` | ok |
| `LinkedVnDto` | `released` | `released` | Release date | null allowed | `String? = null` | ok |
| `LinkedVnDto` | `length` | `length` | Integer, 1 to 5 | null allowed | `Int? = null` | ok |
| `LinkedVnDto` | `lengthMinutes` | `length_minutes` | Integer | null allowed | `Int? = null` | ok |
| `LinkedVnDto` | `image` | `image` | Object | null allowed | `ImageDto? = null` | ok |
| `LinkedVnDto` | `va` | `va` | Array of objects | not marked; elements: not marked | `List<VoiceActorDto> = emptyList()` | ok |

### `POST /character`
| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |
|---|---|---|---|---|---|---|
| `CharacterDto` | `id` | `id` | Character identifier | not marked | `CharacterId` | ok |
| `CharacterDto` | `name` | `name` | String | not marked | `String` | ok |
| `CharacterDto` | `original` | `original` | String | null allowed | `String? = null` | ok |
| `CharacterDto` | `aliases` | `aliases` | Array of strings | not marked; elements: not marked | `List<String> = emptyList()` | ok |
| `CharacterDto` | `description` | `description` | String | null allowed | `String? = null` | ok |
| `CharacterDto` | `image` | `image` | Object | null allowed | `ImageDto? = null` | ok |
| `CharacterDto` | `sex` | `sex` | Array of two strings | null allowed; elements: null allowed | `List<String?> = emptyList()` | ok |
| `CharacterDto` | `gender` | `gender` | Array of two strings | null allowed; elements: null allowed | `List<String?> = emptyList()` | ok |
| `CharacterDto` | `age` | `age` | Integer | null allowed | `Int? = null` | ok |
| `CharacterDto` | `birthday` | `birthday` | Array of two integers (month, day) | null allowed; elements: not marked | `List<Int>? = null` | ok |
| `CharacterDto` | `bloodType` | `blood_type` | String | null allowed | `String? = null` | ok |
| `CharacterDto` | `height` | `height` | Integer | null allowed | `Int? = null` | ok |
| `CharacterDto` | `weight` | `weight` | Integer | null allowed | `Int? = null` | ok |
| `CharacterDto` | `bust` | `bust` | Integer | null allowed | `Int? = null` | ok |
| `CharacterDto` | `waist` | `waist` | Integer | null allowed | `Int? = null` | ok |
| `CharacterDto` | `hips` | `hips` | Integer | null allowed | `Int? = null` | ok |
| `CharacterDto` | `cup` | `cup` | String | null allowed | `String? = null` | ok |
| `CharacterDto` | `traits` | `traits` | Array of objects | not marked; elements: not marked | `List<CharacterTraitDto> = emptyList()` | ok |
| `CharacterDto` | `vns` | `vns` | Array of objects | not marked; elements: not marked | `List<CharacterVnDto> = emptyList()` | ok |
| `CharacterTraitDto` | `id` | `traits[].id` | Trait identifier | not marked | `String` | ok |
| `CharacterTraitDto` | `name` | `traits[].name` | String | not marked | `String` | ok |
| `CharacterTraitDto` | `groupId` | `traits[].group_id` | Trait identifier | not marked | `String? = null` | ok |
| `CharacterTraitDto` | `groupName` | `traits[].group_name` | String | not marked | `String? = null` | ok |
| `CharacterTraitDto` | `spoiler` | `traits[].spoiler` | Integer, 0 to 2 | not marked | `Int? = null` | ok |
| `CharacterTraitDto` | `lie` | `traits[].lie` | Boolean | not marked | `Boolean? = null` | ok |
| `CharacterTraitDto` | `sexual` | `traits[].sexual` | Boolean | not marked | `Boolean? = null` | ok |
| `CharacterVnDto` | `id` | `vns[].id` | VN identifier | not marked | `VnId` | ok |
| `CharacterVnDto` | `role` | `vns[].role` | String | not marked | `String? = null` | ok |
| `CharacterVnDto` | `spoiler` | `vns[].spoiler` | Integer | not marked | `Int? = null` | ok |
| `CharacterVnDto` | `release` | `vns[].release` | Object, usually null | null allowed | `CharacterReleaseRefDto? = null` | ok |
| `CharacterReleaseRefDto` | `id` | `vns[].release.id` | Release identifier | not marked | `ReleaseId` | ok |

### `POST /release`
| DTO | Property | JSON path | Official type | Official nullability | Declared | Verdict |
|---|---|---|---|---|---|---|
| `ReleaseDto` | `id` | `id` | Release identifier | not marked | `ReleaseId` | ok |
| `ReleaseDto` | `title` | `title` | String | not marked | `String` | ok |
| `ReleaseDto` | `alttitle` | `alttitle` | String | null allowed | `String? = null` | ok |
| `ReleaseDto` | `languages` | `languages` | Array of objects | not marked; elements: not marked | `List<ReleaseLanguageDto> = emptyList()` | ok |
| `ReleaseDto` | `platforms` | `platforms` | Array of strings | not marked; elements: not marked | `List<String> = emptyList()` | ok |
| `ReleaseDto` | `media` | `media` | Array of objects | not marked; elements: not marked | `List<ReleaseMediumDto> = emptyList()` | ok |
| `ReleaseDto` | `released` | `released` | Release date | not marked | `String? = null` | ok |
| `ReleaseDto` | `minage` | `minage` | Integer | null allowed | `Int? = null` | ok |
| `ReleaseDto` | `patch` | `patch` | Boolean | not marked | `Boolean? = null` | ok |
| `ReleaseDto` | `freeware` | `freeware` | Boolean | not marked | `Boolean? = null` | ok |
| `ReleaseDto` | `uncensored` | `uncensored` | Boolean | null allowed | `Boolean? = null` | ok |
| `ReleaseDto` | `official` | `official` | Boolean | not marked | `Boolean? = null` | ok |
| `ReleaseDto` | `hasEro` | `has_ero` | Boolean | not marked | `Boolean? = null` | ok |
| `ReleaseDto` | `voiced` | `voiced` | Integer, 1 to 4 | null allowed | `Int? = null` | ok |
| `ReleaseDto` | `resolution` | `resolution` | Null, the string `non-standard` or an array of two integers | null allowed | `JsonElement? = null` | ok |
| `ReleaseDto` | `engine` | `engine` | String | null allowed | `String? = null` | ok |
| `ReleaseDto` | `gtin` | `gtin` | String | null allowed | `String? = null` | ok |
| `ReleaseDto` | `catalog` | `catalog` | String | null allowed | `String? = null` | ok |
| `ReleaseDto` | `notes` | `notes` | String | null allowed | `String? = null` | ok |
| `ReleaseDto` | `vns` | `vns` | Array of objects | not marked; elements: not marked | `List<ReleaseVnDto> = emptyList()` | ok |
| `ReleaseDto` | `producers` | `producers` | Array of objects | not marked; elements: not marked | `List<ReleaseProducerDto> = emptyList()` | ok |
| `ReleaseDto` | `extlinks` | `extlinks` | Array of objects | not marked; elements: not marked | `List<ExtLinkDto> = emptyList()` | ok |
| `ReleaseDto` | `images` | `images` | Array of objects | not marked; elements: not marked | `List<ReleaseImageDto> = emptyList()` | ok |
| `ReleaseLanguageDto` | `lang` | `languages[].lang` | String | not marked | `String` | ok |
| `ReleaseLanguageDto` | `title` | `languages[].title` | String | null allowed | `String? = null` | ok |
| `ReleaseLanguageDto` | `latin` | `languages[].latin` | String | null allowed | `String? = null` | ok |
| `ReleaseLanguageDto` | `mtl` | `languages[].mtl` | Boolean | not marked | `Boolean? = null` | ok |
| `ReleaseLanguageDto` | `main` | `languages[].main` | Boolean | not marked | `Boolean? = null` | ok |
| `ReleaseMediumDto` | `medium` | `media[].medium` | String | not marked | `String` | ok |
| `ReleaseMediumDto` | `qty` | `media[].qty` | Integer, 0 when unknown | not marked | `Int? = null` | ok |
| `ReleaseVnDto` | `id` | `vns[].id` | VN identifier | not marked | `VnId` | ok |
| `ReleaseVnDto` | `rtype` | `vns[].rtype` | String | not marked | `String? = null` | ok |
| `ReleaseProducerDto` | `id` | `producers[].id` | Producer identifier | not marked | `String` | ok |
| `ReleaseProducerDto` | `name` | `producers[].name` | String | not marked | `String? = null` | ok |
| `ReleaseProducerDto` | `original` | `producers[].original` | String | null allowed | `String? = null` | ok |
| `ReleaseProducerDto` | `developer` | `producers[].developer` | Boolean | not marked | `Boolean? = null` | ok |
| `ReleaseProducerDto` | `publisher` | `producers[].publisher` | Boolean | not marked | `Boolean? = null` | ok |
| `ReleaseImageDto` | `id` | `images[].id` | String | not marked | `String? = null` | ok |
| `ReleaseImageDto` | `url` | `images[].url` | String | not marked | `String? = null` | ok |
| `ReleaseImageDto` | `thumbnail` | `images[].thumbnail` | String | not marked | `String? = null` | ok |
| `ReleaseImageDto` | `dims` | `images[].dims` | Array of two integers | not marked; elements: not marked | `List<Int>? = null` | ok |
| `ReleaseImageDto` | `thumbnailDims` | `images[].thumbnail_dims` | Array of two integers | not marked; elements: not marked | `List<Int>? = null` | ok |
| `ReleaseImageDto` | `sexual` | `images[].sexual` | Number 0 to 2 | not marked | `Double? = null` | ok |
| `ReleaseImageDto` | `violence` | `images[].violence` | Number 0 to 2 | not marked | `Double? = null` | ok |
| `ReleaseImageDto` | `votecount` | `images[].votecount` | Integer | not marked | `Int? = null` | ok |
| `ReleaseImageDto` | `type` | `images[].type` | String | not marked | `String? = null` | ok |
| `ReleaseImageDto` | `photo` | `images[].photo` | Boolean | not marked | `Boolean? = null` | ok |
| `ReleaseImageDto` | `vn` | `images[].vn` | VN identifier | null allowed | `VnId? = null` | ok |
| `ReleaseImageDto` | `languages` | `images[].languages` | Array of strings, null for every language of the release | null allowed; elements: not marked | `List<String> = emptyList()` | ok |

## Open points
- Decided (owner, review of the pull request 178, 2026-12-21): a property that the documentation describes without saying that it can be null is not nullable (`not marked`). Only a property that the documentation does not describe at all is `doc silent`, and it is nullable with a default of `null`. The other reading would make `id`, `title` and the other keys of a row nullable.
- The documentation of `POST /character` ends with the line "Missing: gender, instances, voice actor" although `gender` is documented above it (the change log dates it 2025-04-05). The rows follow the documented member.
