# Two regressions in inatrace-backend `main`

> Submitted as pull requests on 31 October 2026, as the maintainers asked:
> [#112](https://github.com/agstack/inatrace-backend/pull/112) and
> [#113](https://github.com/agstack/inatrace-backend/pull/113).

Two patches for `agstack/inatrace-backend`, prepared against `main` at commit `19d0ea3`
(30 October 2026). Each applies cleanly on its own; together:

```bash
git checkout -b fix/stock-order-regressions main
git am 0001-Map-payment-receipts-only-for-an-authenticated-user.patch
git am 0002-Restore-the-transaction-on-stock-order-deletion.patch
```

Neither is a security issue. They showed up while syncing our GIZ fork with `main` and running a
frontend against it.

---

## 1. Reading a stock order with a paid receipt answers 500

**What happens.** Since `1db6e5f` (*enforce explicit public access for QR company certificates*),
`StorageKeyCache.put(key, null)` treats a key without a user as public and throws
`IllegalStateException: A public storage key requires an explicit public scope` when no public
scope is set. That is the right rule, but `StockOrderMapper.toApiStockOrder` still maps the
payments of a stock order with a `null` user:

```java
apiStockOrder.setPayments(entity.getPayments().stream()
        .map(payment -> PaymentMapper.toApiPayment(payment, null)) ...
```

so `GET /api/chain/stock-order/{id}` answers 500 for any stock order that has a payment with a
receipt document. A first-installment payment requires a receipt, so this is the common case for
paid deliveries.

**Reproduce.** Create a purchase order, register a `FIRST_INSTALLMENT` payment with its receipt,
then `GET /api/chain/stock-order/{id}`.

**Fix (patch 0001).** `toApiStockOrder` passes the user it already receives. `PaymentMapper`
leaves the receipt out when there is no user instead of registering it as a public key: a payment
receipt is never public. The other caller with a `null` user is the history mapper
(`toApiStockOrderHistoryItem`), used for the aggregated history and exports. From reading the
code, it fails the same way for histories that include a paid receipt, and with the patch the
receipt is simply omitted there. We did not reproduce this second path end to end.

**Tests.** `PaymentReceiptMappingTest` (3 cases). Against the previous code two of them fail with
the exception above.

**Review follow-up (patch 0006, 2 November 2026).** The maintainers pointed out two gaps, both
right: the target stock orders of a processing order were still mapped with a `null` user (their
activity proofs and evidence documents failed the same way), and the logged-in aggregated history
mapped payments without the user, so the guard left every receipt out. `ProcessingOrderMapper` and
the stock order history mappers now take the user; only the public QR traceability maps without
one. Two more cases in `PaymentReceiptMappingTest`; 375 tests pass on `main` 0a98868. Pushed to
#112 as a90e5fc.

---

## 2. Deleting a stock order answers 500

**What happens.** `69b55e0` (*protect supply chain tenant boundaries*) inserted
`checkPurchaseOrderUserCustomerCompany` between the `@Transactional` annotation and
`deleteStockOrder(Long, CustomUserDetails)`:

```java
@Transactional
private void checkPurchaseOrderUserCustomerCompany(Long userCustomerId, Facility facility) ...

public void deleteStockOrder(Long id, CustomUserDetails user) throws ApiException { ... }
```

The annotation now sits on a private method, which the Spring proxy ignores, and the delete runs
without a transaction: `DELETE /api/chain/stock-order/{id}` fails with
`TransactionRequiredException` at `em.remove` and answers 500.

`StockOrderApiAuthTest` is `@Transactional` at class level, so it runs the endpoint inside the
test's own transaction and did not catch it. A non-transactional MockMvc test of the delete would.

**Fix (patch 0002).** The annotation goes back to the public method.

**Tests.** `StockOrderDeleteTransactionTest` (2 cases): the delete is transactional, and no
private method of `StockOrderService` carries `@Transactional`. Both fail against the previous
code.

---

## What was run

The full suite with both patches: **326 tests, 0 failures** (`mvn test`, JDK 17, MySQL via
Testcontainers).

## 3. Label content loses labor policies and origin locations (patch 0003)

> Submitted as [#116](https://github.com/agstack/inatrace-backend/pull/116) on 31 October 2026.

Creating a label copies the product content. `Responsibility.copy()` returned an empty object, the
copied origin locations were not linked to the label content (orphan rows), and updating the label
content replaced the locations in a detached list, so they were never saved. The patch fixes the
three and adds `ProductLabelContentCopyTest` (2 cases, both fail against `19d0ea3`).

```bash
git am 0003-fix-keep-labor-policies-and-origin-locations-in-label-content.patch
```

## 4. A product with a knowledge blog cannot be deleted (patch 0004)

> Submitted as [#117](https://github.com/agstack/inatrace-backend/pull/117) on 1 November 2026.

`deleteProduct` removed labels and batches but not knowledge blogs, which `Product` does not map, so
the foreign key from `KnowledgeBlog` made the delete fail with a 500; and no route deleted a blog.
The patch removes the blogs with the product, adds `DELETE /api/product/knowledgeBlog/{id}` and
`KnowledgeBlogDeletionTest` (2 cases, both fail against `19d0ea3`).

```bash
git am 0004-fix-delete-knowledge-blogs-with-their-product-and-add-a-delete-route.patch
```

## 5. The company manager is never saved (patch 0005)

> Submitted as [#118](https://github.com/agstack/inatrace-backend/pull/118) on 2 November 2026.

The company profile returns `manager` and the frontend edits it, but `updateCompany` never wrote it
(`Company.setManager` was not called anywhere). The patch saves it and adds
`CompanyApiTest.updateSavesManager` (fails against `19d0ea3`).

```bash
git am 0005-fix-save-the-company-manager-on-profile-update.patch
```

## 7. Deleting a processing action with processing orders answers 500 (patch 0007)

> Submitted as [#122](https://github.com/agstack/inatrace-backend/pull/122) on 2 November 2026.

`deleteProcessingAction` removed the action without checking for processing orders, which keep a
foreign key to it, so the delete failed at commit with a 500. The patch answers a validation error
instead and adds `ProcessingActionApiAuthTest.deleteRefusesActionWithProcessingOrders`.

```bash
git am 0007-fix-refuse-to-delete-a-processing-action-that-has-processing-orders.patch
```

## 8. Deleting a company customer answers 500 (patch 0008)

> Submitted as [#123](https://github.com/agstack/inatrace-backend/pull/123) on 2 November 2026.

An unknown ID failed with a NullPointerException and a customer with orders failed on the foreign key
at commit. The patch answers 400 for both (unknown ID; customer with product or stock orders) and adds
`CompanyCustomerDeletionTest` (3 cases).

```bash
git am 0008-fix-answer-clear-errors-when-deleting-a-company-customer.patch
```

## 12. Deleting a value chain in use answers 500 (patch 0012)

> Submitted as [#132](https://github.com/agstack/inatrace-backend/pull/132) on 3 November 2026
> (issue #131).

Companies, facilities, processing actions and products reference the value chain without cascade, so
deleting one in use failed on the foreign key at commit. The patch counts those references and answers
400; an unused value chain is still deleted with its configuration. `ValueChainDeletionTest` (2 cases).

```bash
git am 0012-fix-refuse-to-delete-a-value-chain-that-is-in-use.patch
```

## 13. Deleting a codebook entry in use answers 500 (patch 0013)

> Submitted as [#137](https://github.com/agstack/inatrace-backend/pull/137) on 6 November 2026
> (issue #136).

Semi-products, product types, facility types, measure unit types and processing evidence types and
fields were removed without checking their references, so deleting one in use failed on the foreign
key at commit. The patch adds `Queries.isReferenced` and answers 400 from each delete; unused entries
are still deleted. `CodebookDeletionTest` (2 cases).

After review (11 November 2026), a second commit: each delete keeps its references in
`IN_USE_REFERENCES`; one parameterized case per reference (24) plus a check of those lists against the
foreign keys in `information_schema`; and `Queries.removeUnreferenced` (remove + flush) so a reference
created concurrently also answers 400, with `CodebookConcurrentDeletionTest` reproducing the race.

```bash
git am 0013-fix-refuse-to-delete-codebook-entries-that-are-in-use.patch
```

## 14. Incomplete farmer addresses break the farmer list and export (patch 0014)

> Submitted as [#143](https://github.com/agstack/inatrace-backend/pull/143) on 8 November 2026
> (issue #142).

A farmer added without an address or a gender (the API accepts both) made the company's farmer
export answer 500; a farmer stored without a country broke the list, the detail and the export, because
`CountryMapper` dereferenced the missing country; and an address without a country answered 500 on add
and edit. The patch makes the mapper and the export tolerate missing values and rejects an address
without a country with 400. `FarmerAndPlotApiTest` (3 cases, plus a check that adding and editing a
farmer stay `@Transactional`). Two commits: the second one moves `@Transactional` back onto
`addUserCustomer`, which the first one had displaced by mistake.

```bash
git am 0014-fix-keep-the-farmer-list-and-export-working-with-incomplete-addresses.patch
```

## Context

Prepared by **Rolando QR** (rolando@centeran.com), DAP team (dap.rocks), as part of an INATrace
consultancy for GIZ. The analysis and the code were produced with LLM assistance, following
written specifications and with human review.
