/*
 * Copyright 2017, 2019, 2026 Uppsala University Library
 *
 * This file is part of Cora.
 *
 *     Cora is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Cora is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with Cora.  If not, see <http://www.gnu.org/licenses/>.
 */

package se.uu.ub.cora.solrsearch;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.solr.client.solrj.request.SolrQuery;
import org.apache.solr.client.solrj.request.SolrQuery.SortClause;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import se.uu.ub.cora.data.DataAtomic;
import se.uu.ub.cora.data.DataGroup;
import se.uu.ub.cora.data.converter.JsonToDataConverterProvider;
import se.uu.ub.cora.data.spies.DataAtomicSpy;
import se.uu.ub.cora.data.spies.DataAttributeSpy;
import se.uu.ub.cora.data.spies.DataGroupSpy;
import se.uu.ub.cora.json.parser.JsonObject;
import se.uu.ub.cora.json.parser.JsonParser;
import se.uu.ub.cora.json.parser.org.OrgJsonParser;
import se.uu.ub.cora.search.SearchResult;
import se.uu.ub.cora.solrindex.OldSolrClientSpy;
import se.uu.ub.cora.solrindex.SolrClientProviderSpy;

public class SolrRecordSearchTest {
	private SolrClientProviderSpy solrClientProvider;
	private OldSearchStorageViewSpy searchStorage;
	private SolrRecordSearch solrSearch;
	private OldSolrClientSpy solrClientSpy;
	private QueryResponseSpy queryResponse;
	private List<String> emptyList = new ArrayList<>();
	private JsonToDataConverterFactorySpy jsonToDataConverterFactory;
	private SearchStorageViewSpy searchStorageView;
	private DataGroupSpy sort;

	@BeforeMethod
	public void beforeMethod() {
		solrClientProvider = new SolrClientProviderSpy();
		searchStorage = new OldSearchStorageViewSpy();
		jsonToDataConverterFactory = new JsonToDataConverterFactorySpy();
		JsonToDataConverterProvider.setJsonToDataConverterFactory(jsonToDataConverterFactory);

		searchStorageView = new SearchStorageViewSpy();
		sort = new DataGroupSpy();

		solrSearch = SolrRecordSearch.createSolrRecordSearchUsingSolrClientProviderAndSearchStorage(
				solrClientProvider, searchStorage);
		solrClientSpy = solrClientProvider.solrClientSpy;
		queryResponse = new QueryResponseSpy();
		solrClientSpy.queryResponse = queryResponse;
	}

	@Test
	public void testInit() {
		assertNotNull(solrSearch);
		SolrQuery solrQueryCreated = (SolrQuery) solrClientSpy.params;
		assertNull(solrQueryCreated);
		assertEquals(solrSearch.onlyForTestGetSearchStorageView(), searchStorage);
	}

	@Test
	public void testGetSolrClientProvider() {
		assertEquals(solrSearch.getSolrClientProvider(), solrClientProvider);
	}

	@Test
	public void testSearchOneParameterNoRecordType() {
		Map<String, String> searchTerms = createSearchTerms("titleSearchTerm", "A title");
		DataGroup searchData = createSearchIncludeDataWithSearchTermIdAndValue(searchTerms);
		SearchResult searchResult = solrSearch
				.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);
		assertNotNull(searchResult.listOfDataGroups);
		String resultFromSpyAsJsonFormattedString = getResultFromSpyAsJsonFormattedString();

		JsonObject jsonObject = (JsonObject) jsonToDataConverterFactory.jsonValue;
		jsonObject.toJsonFormattedString();
		assertEquals(jsonObject.toJsonFormattedString(), resultFromSpyAsJsonFormattedString);

		SolrQuery solrQueryCreated = (SolrQuery) solrClientSpy.params;
		assertEquals(solrQueryCreated.getQuery(), "title_s:(A title)");

		assertEquals(searchStorage.searchTermIds.get(0), "titleSearchTerm");
		assertEquals(searchStorage.collectIndexTermIds.get(0), "titleIndexTerm");
		assertEquals((int) solrQueryCreated.getRows(), 100);
	}

	private Map<String, String> createSearchTerms(String searchTermId, String searchTermValue) {
		Map<String, String> searchTerms = new HashMap<>();
		searchTerms.put(searchTermId, searchTermValue);
		return searchTerms;
	}

	private String getResultFromSpyAsJsonFormattedString() {
		String resultFromSpy = (String) solrClientSpy.queryResponse.getResults().get(0)
				.getFirstValue("recordAsJson");

		JsonParser jsonParser = new OrgJsonParser();
		JsonObject jsonValue = (JsonObject) jsonParser.parseString(resultFromSpy);
		return jsonValue.toJsonFormattedString();
	}

	private DataGroup createSearchIncludeDataWithSearchTermIdAndValue(
			Map<String, String> searchTerms) {
		DataGroup searchData = createSearchDataGroupWithMinimumNecessaryParts();
		DataGroup include = searchData.getFirstGroupWithNameInData("include");
		DataGroup includePart = include.getFirstGroupWithNameInData("includePart");
		for (String searchTerm : searchTerms.keySet()) {
			includePart.addChild(new OldDataAtomicSpy(searchTerm, searchTerms.get(searchTerm)));
		}
		return searchData;
	}

	private DataGroup createSearchDataGroupWithMinimumNecessaryParts() {
		return createMinimumSearchData();
	}

	private DataGroup createMinimumSearchData() {
		DataGroup searchData = new OldDataGroupSpy("bookSearch");
		DataGroup include = new OldDataGroupSpy("include");
		searchData.addChild(include);
		DataGroup includePart = new OldDataGroupSpy("includePart");
		include.addChild(includePart);
		return searchData;
	}

	@DataProvider(name = "indexTypeSuffixes")
	public Object[][] indexTypeSuffixes() {
		Object[] stringTest = { "indexTypeString", "_s" };
		Object[] booleanTest = { "indexTypeBoolean", "_b" };
		Object[] dateTest = { "indexTypeDate", "_dt" };
		Object[] numberTest = { "indexTypeNumber", "_l" };
		Object[] textSortTest = { "indexTypeTextSort", "_tsort" };
		Object[] textTest = { "indexTypeText", "_t" };

		return new Object[][] { stringTest, booleanTest, dateTest, numberTest, textSortTest,
				textTest };
	}

	@Test(dataProvider = "indexTypeSuffixes")
	public void testIndexTypeGeneratesCorrectQueryParamSuffix(String indexType,
			String expectedSuffix) {
		SolrQuery solrQueryCreated = performIncludeSearchForIndexType(indexType);
		String suffix = extractCreatedParameterSuffix(solrQueryCreated);

		assertEquals(suffix, expectedSuffix);
	}

	private String extractCreatedParameterSuffix(SolrQuery solrQueryCreated) {
		String query = solrQueryCreated.getQuery();
		return query.substring(query.indexOf('_'), query.indexOf(':'));
	}

	private SolrQuery performIncludeSearchForIndexType(String indexType) {
		searchStorage.indexTypeToReturn = indexType;
		Map<String, String> searchTerms = createSearchTerms("titleSearchTerm", "A title");
		DataGroup searchData = createSearchIncludeDataWithSearchTermIdAndValue(searchTerms);
		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		return (SolrQuery) solrClientSpy.params;
	}

	@Test
	public void testReturnNumberOfRecordsFound() {
		DataGroup searchData = createSearchDataGroupWithMinimumNecessaryParts();

		SearchResult searchResult = solrSearch
				.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);
		assertEquals(searchResult.start, 1);
		assertEquals(searchResult.totalNumberOfMatches, 1);
	}

	@Test
	public void testReturnThreeRecords() {
		queryResponse.noOfDocumentsToReturn = 3;
		queryResponse.noOfDocumentsFound = 42;

		DataGroup searchData = createSearchDataGroupWithMinimumNecessaryParts();

		SearchResult searchResult = solrSearch
				.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);
		assertEquals(searchResult.listOfDataGroups.size(), 3);
		assertEquals(searchResult.start, 1);
		assertEquals(searchResult.totalNumberOfMatches, 42);
	}

	@Test
	public void testSearchWithLimitOnRows() {
		int rows = 2;
		DataGroup searchData = createMinimumSearchData();
		searchData.addChild(new OldDataAtomicSpy("rows", String.valueOf(rows)));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		assertEquals((int) ((SolrQuery) solrClientSpy.params).getStart(), 0);
		assertEquals((int) ((SolrQuery) solrClientSpy.params).getRows(), rows);
	}

	@Test
	public void testSearchWithOtherLimitOnRows() {
		int rows = 5;
		DataGroup searchData = createMinimumSearchData();
		searchData.addChild(new OldDataAtomicSpy("rows", String.valueOf(rows)));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		assertEquals((int) ((SolrQuery) solrClientSpy.params).getStart(), 0);
		assertEquals((int) ((SolrQuery) solrClientSpy.params).getRows(), rows);
	}

	@Test
	public void testSearchWhenRowsNotAnInt() {
		DataGroup searchData = createMinimumSearchData();
		searchData.addChild(new OldDataAtomicSpy("rows", "notAnInt"));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		assertEquals((int) ((SolrQuery) solrClientSpy.params).getStart(), 0);
		assertEquals((int) ((SolrQuery) solrClientSpy.params).getRows(), 100);
	}

	@Test
	public void testSearchFromStartPosition() {
		int start = 2;
		DataGroup searchData = createMinimumSearchData();
		searchData.addChild(new OldDataAtomicSpy("start", String.valueOf(start)));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		SolrQuery solrQuery = (SolrQuery) solrClientSpy.params;
		assertEquals((int) solrQuery.getStart(), start - 1);
		assertEquals((int) solrQuery.getRows(), 100);
	}

	@Test
	public void testSearchFromOtherStartPosition() {
		int start = 7;
		DataGroup searchData = createMinimumSearchData();
		searchData.addChild(new OldDataAtomicSpy("start", String.valueOf(start)));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		assertEquals((int) ((SolrQuery) solrClientSpy.params).getStart(), start - 1);
		assertEquals((int) ((SolrQuery) solrClientSpy.params).getRows(), 100);
	}

	@Test
	public void testSearchFromStartPositionStartNotAnInt() {
		DataGroup searchData = createMinimumSearchData();
		searchData.addChild(new OldDataAtomicSpy("start", "notAnInt"));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		SolrQuery solrQuery = (SolrQuery) solrClientSpy.params;
		assertEquals((int) solrQuery.getStart(), 0);
		assertEquals((int) solrQuery.getRows(), 100);
	}

	@Test
	public void testSearchFromStartPositionWithLimitOnRows() {
		int start = 42;
		int rows = 23;
		DataGroup searchData = createMinimumSearchData();
		searchData.addChild(new OldDataAtomicSpy("start", String.valueOf(start)));
		searchData.addChild(new OldDataAtomicSpy("rows", String.valueOf(rows)));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		assertEquals((int) ((SolrQuery) solrClientSpy.params).getStart(), start - 1);
		assertEquals((int) ((SolrQuery) solrClientSpy.params).getRows(), rows);
	}

	@Test
	public void testSearchFromStartPositionWithLimitOnRowsInABodyOfDocuments() {
		int start = 42;
		int rows = 23;
		int documentsToFind = 42341;
		queryResponse.noOfDocumentsFound = documentsToFind;
		queryResponse.noOfDocumentsToReturn = rows;

		DataGroup searchData = createMinimumSearchData();
		searchData.addChild(new OldDataAtomicSpy("start", String.valueOf(start)));
		searchData.addChild(new OldDataAtomicSpy("rows", String.valueOf(rows)));

		SearchResult result = solrSearch
				.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		assertEquals(result.totalNumberOfMatches, documentsToFind);
		assertEquals(result.start, 42);
		assertEquals(result.listOfDataGroups.size(), rows);
	}

	@Test(expectedExceptions = SolrSearchException.class)
	public void testSearchErrorException() {
		solrClientProvider.returnErrorThrowingClient = true;
		queryResponse.noOfDocumentsToReturn = 3;

		DataGroup searchData = createSearchDataGroupWithMinimumNecessaryParts();

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);
	}

	@Test
	public void testSearchUndefinedFieldErrorException() {
		solrClientProvider.returnErrorThrowingClient = true;
		solrClientProvider.errorMessage = "Error from server at http://localhost:8983/solr/coracore: undefined field testNewsTitleSearchTerm";

		Map<String, String> searchTerms = createSearchTerms("anUnindexedTerm", "A title");
		DataGroup searchData = createSearchIncludeDataWithSearchTermIdAndValue(searchTerms);

		SearchResult searchResult = solrSearch
				.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);
		assertEquals(searchResult.listOfDataGroups.size(), 0);
	}

	@Test
	public void testSearchOneParameterOneRecordType() {
		Map<String, String> searchTerms = createSearchTerms("titleSearchTerm", "A title");
		DataGroup searchData = createSearchIncludeDataWithSearchTermIdAndValue(searchTerms);

		List<String> recordTypeList = new ArrayList<>();
		recordTypeList.add("someRecordType");
		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(recordTypeList, searchData);

		SolrQuery solrQueryCreated = (SolrQuery) solrClientSpy.params;
		String[] createdFilterQueries = solrQueryCreated.getFilterQueries();
		assertEquals(createdFilterQueries[0], "type:someRecordType");
	}

	@Test
	public void testSearchOneParameterTwoRecordType() {
		Map<String, String> searchTerms = createSearchTerms("titleSearchTerm", "A title");
		DataGroup searchData = createSearchIncludeDataWithSearchTermIdAndValue(searchTerms);

		List<String> recordTypeList = new ArrayList<>();
		recordTypeList.add("someRecordType");
		recordTypeList.add("someOtherRecordType");
		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(recordTypeList, searchData);

		SolrQuery solrQueryCreated = (SolrQuery) solrClientSpy.params;
		String[] createdFilterQueries = solrQueryCreated.getFilterQueries();
		assertEquals(createdFilterQueries[0],
				"type:someRecordType" + " OR " + "type:someOtherRecordType");
	}

	@Test
	public void testSearchOneParameterWithColonCharacterOneRecordType() {
		Map<String, String> searchTerms = createSearchTerms("titleSearchTerm",
				"A title: with a colon character");
		DataGroup searchData = createSearchIncludeDataWithSearchTermIdAndValue(searchTerms);

		List<String> recordTypeList = new ArrayList<>();
		recordTypeList.add("someRecordType");
		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(recordTypeList, searchData);

		SolrQuery solrQueryCreated = (SolrQuery) solrClientSpy.params;
		assertEquals(solrQueryCreated.getQuery(), "title_s:(A title\\: with a colon character)");

		String[] createdFilterQueries = solrQueryCreated.getFilterQueries();
		assertEquals(createdFilterQueries[0], "type:someRecordType");
	}

	@Test
	public void testSearchLInkedDataOneParameterOneRecordType() {
		Map<String, String> searchTerms = createSearchTerms("linkedTextSearchTerm",
				"textToSearchFor");
		DataGroup searchData = createSearchIncludeDataWithSearchTermIdAndValue(searchTerms);

		List<String> recordTypeList = new ArrayList<>();
		recordTypeList.add("someRecordType");
		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(recordTypeList, searchData);

		SolrQuery solrQueryCreated = (SolrQuery) solrClientSpy.params;
		String[] createdFilterQueries = solrQueryCreated.getFilterQueries();
		assertEquals(createdFilterQueries[0], "type:someRecordType");
		assertEquals(solrQueryCreated.getQuery(),
				"{!join from=id to=textId_s}swedish_t:textToSearchFor AND type:coraText");
	}

	@Test
	public void testSearchTwoParameterNoRecordType() {
		Map<String, String> searchTerms = createSearchTerms("titleSearchTerm", "Uppsala");
		searchTerms.put("authorSearchTerm", "Eriksson");
		DataGroup searchData = createSearchIncludeDataWithSearchTermIdAndValue(searchTerms);
		SearchResult searchResult = solrSearch
				.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);
		assertNotNull(searchResult.listOfDataGroups);
		String resultFromSpyAsJsonFormattedString = getResultFromSpyAsJsonFormattedString();

		JsonObject jsonObject = (JsonObject) jsonToDataConverterFactory.jsonValue;
		jsonObject.toJsonFormattedString();
		assertEquals(jsonObject.toJsonFormattedString(), resultFromSpyAsJsonFormattedString);

		SolrQuery solrQueryCreated = (SolrQuery) solrClientSpy.params;
		assertEquals(solrQueryCreated.getQuery(), "author_s:(Eriksson) AND title_s:(Uppsala)");

		assertEquals(searchStorage.searchTermIds.get(0), "authorSearchTerm");
		assertEquals(searchStorage.collectIndexTermIds.get(0), "authorIndexTerm");
		assertEquals(searchStorage.searchTermIds.get(1), "titleSearchTerm");
		assertEquals(searchStorage.collectIndexTermIds.get(1), "titleIndexTerm");
		assertEquals((int) solrQueryCreated.getRows(), 100);
	}

	@Test
	public void testSearchTwoParametersOneRecordType() {
		Map<String, String> searchTerms = createSearchTerms("titleSearchTerm", "Uppsala");
		searchTerms.put("authorSearchTerm", "Eriksson");
		DataGroup searchData = createSearchIncludeDataWithSearchTermIdAndValue(searchTerms);

		List<String> recordTypeList = new ArrayList<>();
		recordTypeList.add("someRecordType");
		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(recordTypeList, searchData);

		SolrQuery solrQueryCreated = (SolrQuery) solrClientSpy.params;
		assertEquals(solrQueryCreated.getQuery(), "author_s:(Eriksson) AND title_s:(Uppsala)");
		String[] createdFilterQueries = solrQueryCreated.getFilterQueries();
		assertEquals(createdFilterQueries[0], "type:someRecordType");
	}

	@Test
	public void testSearchOneParameterWithOneSortAsc() {
		DataGroupSpy searchData = defaultSearchForSortTests();
		addIndexTermToStorageView("titleIndexTerm", "indexTypeString", "title");
		addSortTerms(searchData, new Term("titleIndexTerm", "asc"));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		List<SortClause> sorts = getStortsFromSpies();
		SortClause term1 = sorts.get(0);
		assertEquals(term1.getItem(), "title_s");
		assertEquals(term1.getOrder(), SolrQuery.ORDER.asc);
	}

	@Test
	public void testSearchOneParameterWithOneSortDesc() {
		DataGroupSpy searchData = defaultSearchForSortTests();
		addIndexTermToStorageView("titleIndexTerm", "indexTypeString", "title");
		addSortTerms(searchData, new Term("titleIndexTerm", "desc"));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		List<SortClause> sorts = getStortsFromSpies();
		SortClause term1 = sorts.get(0);
		assertEquals(term1.getItem(), "title_s");
		assertEquals(term1.getOrder(), SolrQuery.ORDER.desc);
	}

	@Test
	public void testSearchOneParameterWithMultipleSortsAndDefault() {
		DataGroupSpy searchData = defaultSearchForSortTests();
		addIndexTermToStorageView("stringIndexTerm", "indexTypeString", "string");
		addIndexTermToStorageView("booleanIndexTerm", "indexTypeBoolean", "boolean");
		addIndexTermToStorageView("dateIndexTerm", "indexTypeDate", "date");
		addIndexTermToStorageView("numberIndexTerm", "indexTypeNumber", "number");
		addIndexTermToStorageView("textSortIndexTerm", "indexTypeTextSort", "textsort");
		addIndexTermToStorageView("textIndexTerm", "indexTypeText", "text");
		addSortTerms(searchData, new Term("stringIndexTerm", "desc"),
				new Term("booleanIndexTerm", "desc"), new Term("dateIndexTerm", "asc"),
				new Term("numberIndexTerm", "asc"), new Term("textSortIndexTerm", "desc"),
				new Term("textIndexTerm", "desc"));
		addDefaultSortTerm(searchData, new Term("score", "asc"));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		List<SortClause> sorts = getStortsFromSpies();
		assertSort(sorts, 0, "string_s", SolrQuery.ORDER.desc);
		assertSort(sorts, 1, "boolean_b", SolrQuery.ORDER.desc);
		assertSort(sorts, 2, "date_dt", SolrQuery.ORDER.asc);
		assertSort(sorts, 3, "number_l", SolrQuery.ORDER.asc);
		assertSort(sorts, 4, "textsort_tsort", SolrQuery.ORDER.desc);
		assertSort(sorts, 5, "text_t", SolrQuery.ORDER.desc);
		assertSort(sorts, 6, "score", SolrQuery.ORDER.asc);
	}

	@Test
	public void testSearchOneParameterWithSpecialSortScore() {
		DataGroupSpy searchData = defaultSearchForSortTests();
		addSortTerms(searchData, new Term("score", "desc"));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		List<SortClause> sorts = getStortsFromSpies();
		assertSort(sorts, 0, "score", SolrQuery.ORDER.desc);
	}

	@Test
	public void testSearchOneParameterWithSpecialSortId() {
		DataGroupSpy searchData = defaultSearchForSortTests();
		addSortTerms(searchData, new Term("id", "asc"));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		List<SortClause> sorts = getStortsFromSpies();
		assertSort(sorts, 0, "id", SolrQuery.ORDER.asc);
	}

	@Test
	public void testSearchOneParameterWithDefaultSort() {
		DataGroupSpy searchData = defaultSearchForSortTests();
		addIndexTermToStorageView("stringIndexTerm", "indexTypeString", "string");
		addDefaultSortTerm(searchData, new Term("stringIndexTerm", "desc"));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		List<SortClause> sorts = getStortsFromSpies();
		assertSort(sorts, 0, "string_s", SolrQuery.ORDER.desc);
	}

	@DataProvider(name = "defaultSortTerms")
	public Object[][] defaultSortTerms() {
		Object[] stringTest = { "stringIndexTerm", "indexTypeString", "string", "string_s",
				SolrQuery.ORDER.desc };
		Object[] booleanTest = { "booleanIndexTerm", "indexTypeBoolean", "boolean", "boolean_b",
				SolrQuery.ORDER.desc };
		Object[] dateTest = { "dateIndexTerm", "indexTypeDate", "date", "date_dt",
				SolrQuery.ORDER.asc };
		Object[] numberTest = { "numberIndexTerm", "indexTypeNumber", "number", "number_l",
				SolrQuery.ORDER.asc };
		Object[] textSortTest = { "textSortIndexTerm", "indexTypeTextSort", "textsort",
				"textsort_tsort", SolrQuery.ORDER.desc };
		Object[] textTest = { "textIndexTerm", "indexTypeText", "text", "text_t",
				SolrQuery.ORDER.desc };
		return new Object[][] { stringTest, booleanTest, dateTest, numberTest, textSortTest,
				textTest };
	}

	@Test(dataProvider = "defaultSortTerms")
	public void testSearchOneParameterWithDefaultSort(String termName, String indexType,
			String termValue, String expectedSortField, SolrQuery.ORDER expectedOrder) {

		DataGroupSpy searchData = defaultSearchForSortTests();
		addIndexTermToStorageView(termName, indexType, termValue);
		addDefaultSortTerm(searchData, new Term(termName, expectedOrder.toString()));

		solrSearch.searchUsingListOfRecordTypesToSearchInAndSearchData(emptyList, searchData);

		List<SortClause> sorts = getStortsFromSpies();
		assertSort(sorts, 0, expectedSortField, expectedOrder);
	}

	private void assertSort(List<SortClause> sorts, int index, String field,
			SolrQuery.ORDER order) {
		SortClause term1 = sorts.get(index);
		assertEquals(term1.getItem(), field);
		assertEquals(term1.getOrder(), order);
	}

	private DataGroupSpy defaultSearchForSortTests() {
		solrSearch = SolrRecordSearch.createSolrRecordSearchUsingSolrClientProviderAndSearchStorage(
				solrClientProvider, searchStorageView);
		Map<String, String> searchTerms = createSearchTerms("titleSearchTerm", "A title");
		return createSearchIncludeDataWithSearchTermIdAndValueNew(searchTerms);
	}

	private void addIndexTermToStorageView(Object indexTermId, String indexType,
			Object indexFieldName) {

		DataGroupSpy indexTerm = new DataGroupSpy();
		DataGroupSpy extraData = new DataGroupSpy();
		indexTerm.MRV.setSpecificReturnValuesSupplier("getFirstGroupWithNameInData",
				() -> extraData, "extraData");

		extraData.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> indexType, "indexType");
		extraData.MRV.setSpecificReturnValuesSupplier("getFirstAtomicValueWithNameInData",
				() -> indexFieldName, "indexFieldName");

		searchStorageView.MRV.setSpecificReturnValuesSupplier("getCollectIndexTerm",
				() -> indexTerm, indexTermId);
	}

	private List<SortClause> getStortsFromSpies() {
		SolrQuery solrQueryCreated = (SolrQuery) solrClientSpy.params;
		return solrQueryCreated.getSorts();
	}

	private record Term(String indexTermId, String direction) {
	}

	private void addSortTerms(DataGroupSpy searchData, Term... terms) {
		searchData.MRV.setSpecificReturnValuesSupplier("containsChildOfTypeAndName", () -> true,
				DataGroup.class, "sort");
		searchData.MRV.setSpecificReturnValuesSupplier("getFirstGroupWithNameInData", () -> sort,
				"sort");
		List<DataAtomicSpy> sorts = new ArrayList<>();
		for (Term term : terms) {
			DataAtomicSpy term1 = new DataAtomicSpy();
			term1.MRV.setDefaultReturnValuesSupplier("getNameInData", () -> "term");
			term1.MRV.setDefaultReturnValuesSupplier("getValue", () -> term.indexTermId);

			DataAttributeSpy direction = new DataAttributeSpy();
			direction.MRV.setDefaultReturnValuesSupplier("getValue", () -> term.direction);

			term1.MRV.setSpecificReturnValuesSupplier("getAttribute", () -> direction, "direction");
			// sort
			sorts.add(term1);
		}
		sort.MRV.setSpecificReturnValuesSupplier("getChildrenOfTypeAndName", () -> sorts,
				DataAtomic.class, "sort");
	}

	private void addDefaultSortTerm(DataGroupSpy searchData, Term term) {
		searchData.MRV.setSpecificReturnValuesSupplier("containsChildOfTypeAndName", () -> true,
				DataGroup.class, "sort");
		searchData.MRV.setSpecificReturnValuesSupplier("getFirstGroupWithNameInData", () -> sort,
				"sort");
		sort.MRV.setSpecificReturnValuesSupplier("containsChildOfTypeAndName", () -> true,
				DataAtomic.class, "default");
		DataAtomicSpy defaultSort = new DataAtomicSpy();
		defaultSort.MRV.setDefaultReturnValuesSupplier("getNameInData", () -> "default");
		defaultSort.MRV.setDefaultReturnValuesSupplier("getValue", () -> term.indexTermId);

		DataAttributeSpy direction = new DataAttributeSpy();
		direction.MRV.setDefaultReturnValuesSupplier("getValue", () -> term.direction);

		defaultSort.MRV.setSpecificReturnValuesSupplier("getAttribute", () -> direction,
				"direction");
		sort.MRV.setSpecificReturnValuesSupplier("getFirstChildOfTypeAndName", () -> defaultSort,
				DataAtomic.class, "default");
	}

	private DataGroupSpy createSearchIncludeDataWithSearchTermIdAndValueNew(
			Map<String, String> searchTerms) {
		DataGroupSpy includePart = new DataGroupSpy();
		List<DataAtomicSpy> children = new ArrayList<>();
		for (String searchTerm : searchTerms.keySet()) {
			DataAtomicSpy term = new DataAtomicSpy();
			term.MRV.setDefaultReturnValuesSupplier("getNameInData", () -> searchTerm);
			term.MRV.setDefaultReturnValuesSupplier("getValue", () -> searchTerms.get(searchTerm));
			children.add(term);
		}
		includePart.MRV.setDefaultReturnValuesSupplier("getChildren", () -> children);

		DataGroupSpy include = new DataGroupSpy();
		include.MRV.setSpecificReturnValuesSupplier("getFirstGroupWithNameInData",
				() -> includePart, "includePart");

		DataGroupSpy search = new DataGroupSpy();
		search.MRV.setSpecificReturnValuesSupplier("getFirstGroupWithNameInData", () -> include,
				"include");
		return search;
	}
}
