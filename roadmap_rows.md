# Collections & Rows Roadmap

This document outlines the current progress and statuses of the requested improvements for the Collections and Collection Rows features.

## ✅ Completed

- **Add filters and search**: 
  - *Status*: **DONE**
  - *Details*: Implemented a neumorphic search bar on the Collections view page. Updated the SQL layer (`SqlStorage`) to support case-insensitive searches through the name and translation columns, providing real-time filtering of items.

- **Add convenient way to add preview photos to Rows**:
  - *Status*: **DONE**
  - *Details*: Added a FileKit picker in the Row details page to select images directly. Used Coil's `AsyncImage` to efficiently load and preview images within the row. Supported saving the image into the workspace resources directory and storing its relative path.

- **Grid type of view for different types of contents**:
  - *Status*: **DONE**
  - *Details*: Created the `CollectionMediaGrid` view explicitly for visual-heavy content (Anime, Films, Books). The Collections page now automatically toggles between the Word datatable and Media grid depending on the `CollectionViewType`.

- **Improve viewing of reference tags linked to rows**:
  - *Status*: **DONE**
  - *Details*: Added a "Linked References" section at the bottom of the row details page that automatically retrieves and displays the connected Tags using a reactive data pipeline.

## 🚧 In Progress / Partially Done

- **Improve viewing of references (rows, files, wiki links)**:
  - *Status*: **DONE**
  - *Details*: Tag links are clickable and route to their respective pages. Wiki links parsed natively within the Row's properties can be clicked using Ctrl/Cmd-Click to traverse to the linked document or row natively.

## 📝 To Do (Not Done)

- **Enhanced Datatable UI improvements**:
  - *Status*: **DONE**
  - *Details*: Added client-side sorting support to the Datatable headers. Users can click column names to sort their vocabulary and easily reverse the sort order. Header UI also polished to provide visual feedback for sorting direction.

- **Support for Wiki Links / Markdown parsing in Row notes**:
  - *Status*: **DONE**
  - *Details*: Integrated `WikiLinkVisualTransformation` and custom pointer input detection directly into Row property fields. Links inside Translation, Pronunciation, or Example Sentences are visually highlighted as links and clickable.
