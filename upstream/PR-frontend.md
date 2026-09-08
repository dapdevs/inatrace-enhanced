# Fix null safety for records without an address

## What happens

Several screens break when a farmer or collector has no address registered. The symptom is
different in each place, which is why it looks like unrelated bugs:

| Screen | What the user sees |
|--------|--------------------|
| Farmers and collectors list | The first row with data and the rest blank, even though the API returns every record |
| Farmer edit form | The form sections render empty |
| Plots editor | The section is half built, with no list manager |
| Farmer import | The duplicates list fails to render |

## Why

The templates read `something.property` without safe navigation. When the control or the object
does not exist, the expression throws a `TypeError` during change detection, and Angular aborts
the rendering of everything that comes after it. That is why the first row appears and the rest
does not.

The root cause is one assumption: **the model allows records without an address, but a good part
of the interface takes for granted that they have one.**

Three details worth noting:

- `location-form` subscribes to `address.country` without checking the control exists. Since it
  is a shared component, the failure surfaces on screens that do not seem related to it.
- `(form.get('x') as FormArray).controls` does not protect anything. The cast is TypeScript only;
  at runtime `get()` still returns `null`. These getters are called from the template, so they
  throw on **every** change detection cycle.
- In `plots-form`, the map pin was built with `longitude: …value.latitude`. The longitude was
  taking the latitude, so the marker landed at (lat, lat). It went unnoticed because the section
  was already broken by the first error.

## How it was found

Working with data imported from a previous system, where the farmers had no address. On an
installation with complete data this never shows up.

## What the patch does

Safe navigation on the affected expressions, guards on the subscriptions, getters returning an
empty list instead of null, and the latitude/longitude assignment corrected.

No behaviour changes for records that do have an address.
