package com.logsmith.search.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.opensearch.client.opensearch._types.aggregations.Aggregate;
import org.opensearch.client.opensearch._types.aggregations.Buckets;
import org.opensearch.client.opensearch._types.aggregations.DoubleTermsAggregate;
import org.opensearch.client.opensearch._types.aggregations.DoubleTermsBucket;
import org.opensearch.client.opensearch._types.aggregations.LongTermsAggregate;
import org.opensearch.client.opensearch._types.aggregations.LongTermsBucket;
import org.opensearch.client.opensearch._types.aggregations.LongTermsBucketKey;
import org.opensearch.client.opensearch._types.aggregations.StringTermsAggregate;
import org.opensearch.client.opensearch._types.aggregations.StringTermsBucket;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("AggregationService#extractTermsBuckets")
class ExtractTermsBucketsTest {

    private final AggregationService service = new AggregationService(
            null, null, null, null);

    @Test
    @DisplayName("returns empty list for null aggregate")
    void nullAggregate() {
        assertThat(service.extractTermsBuckets(null)).isEmpty();
    }

    @Test
    @DisplayName("extracts keyword (string) term buckets")
    @SuppressWarnings("unchecked")
    void stringTerms() {
        StringTermsBucket get = mock(StringTermsBucket.class);
        when(get.key()).thenReturn("GET");
        when(get.docCount()).thenReturn(120L);

        StringTermsBucket post = mock(StringTermsBucket.class);
        when(post.key()).thenReturn("POST");
        when(post.docCount()).thenReturn(40L);

        StringTermsAggregate agg = mock(StringTermsAggregate.class);
        Buckets<StringTermsBucket> buckets = mock(Buckets.class);
        when(buckets.array()).thenReturn(List.of(get, post));
        when(agg.buckets()).thenReturn(buckets);

        Aggregate aggregate = mock(Aggregate.class);
        when(aggregate.isSterms()).thenReturn(true);
        when(aggregate.sterms()).thenReturn(agg);

        List<AggregationService.TermBucket> result = service.extractTermsBuckets(aggregate);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).key()).isEqualTo("GET");
        assertThat(result.get(0).docCount()).isEqualTo(120L);
        assertThat(result.get(1).key()).isEqualTo("POST");
    }

    @Test
    @DisplayName("extracts numeric (long) term buckets using keyAsString")
    @SuppressWarnings("unchecked")
    void longTerms() {
        LongTermsBucket status200 = mock(LongTermsBucket.class);
        when(status200.keyAsString()).thenReturn("200");
        when(status200.docCount()).thenReturn(300L);

        LongTermsBucket status500 = mock(LongTermsBucket.class);
        when(status500.keyAsString()).thenReturn("500");
        when(status500.docCount()).thenReturn(5L);

        LongTermsAggregate agg = mock(LongTermsAggregate.class);
        Buckets<LongTermsBucket> buckets = mock(Buckets.class);
        when(buckets.array()).thenReturn(List.of(status200, status500));
        when(agg.buckets()).thenReturn(buckets);

        Aggregate aggregate = mock(Aggregate.class);
        when(aggregate.isSterms()).thenReturn(false);
        when(aggregate.isLterms()).thenReturn(true);
        when(aggregate.lterms()).thenReturn(agg);

        List<AggregationService.TermBucket> result = service.extractTermsBuckets(aggregate);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).key()).isEqualTo("200");
        assertThat(result.get(0).docCount()).isEqualTo(300L);
        assertThat(result.get(1).key()).isEqualTo("500");
        // Crucially, no 'LongTermsBucketKey@hashcode' junk:
        assertThat(result.get(0).key()).doesNotContain("@");
    }

    @Test
    @DisplayName("extracts numeric (double) term buckets")
    @SuppressWarnings("unchecked")
    void doubleTerms() {
        DoubleTermsBucket b = mock(DoubleTermsBucket.class);
        when(b.keyAsString()).thenReturn("1.5");
        when(b.docCount()).thenReturn(10L);

        DoubleTermsAggregate agg = mock(DoubleTermsAggregate.class);
        Buckets<DoubleTermsBucket> buckets = mock(Buckets.class);
        when(buckets.array()).thenReturn(List.of(b));
        when(agg.buckets()).thenReturn(buckets);

        Aggregate aggregate = mock(Aggregate.class);
        when(aggregate.isSterms()).thenReturn(false);
        when(aggregate.isLterms()).thenReturn(false);
        when(aggregate.isDterms()).thenReturn(true);
        when(aggregate.dterms()).thenReturn(agg);

        List<AggregationService.TermBucket> result = service.extractTermsBuckets(aggregate);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).key()).isEqualTo("1.5");
        assertThat(result.get(0).docCount()).isEqualTo(10L);
    }

    @Test
    @DisplayName("unwraps a real LongTermsBucketKey into its numeric value (no hashcode)")
    @SuppressWarnings("unchecked")
    void longTermsWithRealKeyWrapper() {
        // Build an actual LongTermsBucketKey (signed variant) so we exercise the
        // TaggedUnion fallback path — not a mocked keyAsString like the other tests.
        LongTermsBucketKey signedKey = LongTermsBucketKey.of(k -> k.signed(24503L));

        LongTermsBucket bucket = mock(LongTermsBucket.class);
        when(bucket.key()).thenReturn(signedKey);
        // keyAsString is @Nullable on LongTermsBucket and is often absent for numeric
        // terms — simulate that to prove we do NOT fall back to wrapper.toString().
        when(bucket.keyAsString()).thenReturn(null);
        when(bucket.docCount()).thenReturn(7L);

        LongTermsAggregate agg = mock(LongTermsAggregate.class);
        Buckets<LongTermsBucket> buckets = mock(Buckets.class);
        when(buckets.array()).thenReturn(List.of(bucket));
        when(agg.buckets()).thenReturn(buckets);

        Aggregate aggregate = mock(Aggregate.class);
        when(aggregate.isSterms()).thenReturn(false);
        when(aggregate.isLterms()).thenReturn(true);
        when(aggregate.lterms()).thenReturn(agg);

        List<AggregationService.TermBucket> result = service.extractTermsBuckets(aggregate);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).key()).isEqualTo("24503");
        assertThat(result.get(0).docCount()).isEqualTo(7L);
        assertThat(result.get(0).key())
                .as("must never surface the LongTermsBucketKey wrapper's default toString")
                .doesNotContain("@")
                .doesNotContain("LongTermsBucketKey");
    }

    @Test
    @DisplayName("unwrapLongTermsKey handles unsigned variant")
    void unsignedLongTermsKey() {
        LongTermsBucketKey unsigned = LongTermsBucketKey.of(k -> k.unsigned("18446744073709551615"));
        assertThat(AggregationService.unwrapLongTermsKey(unsigned))
                .isEqualTo("18446744073709551615");
    }

    @Test
    @DisplayName("unwrapLongTermsKey returns empty for null")
    void nullLongTermsKey() {
        assertThat(AggregationService.unwrapLongTermsKey(null)).isEmpty();
    }

    @Test
    @DisplayName("returns empty list (no exception) for unknown variant")
    void unknownVariant() {
        Aggregate aggregate = mock(Aggregate.class);
        when(aggregate.isSterms()).thenReturn(false);
        when(aggregate.isLterms()).thenReturn(false);
        when(aggregate.isDterms()).thenReturn(false);

        List<AggregationService.TermBucket> result = service.extractTermsBuckets(aggregate);

        assertThat(result).isEmpty();
    }
}
