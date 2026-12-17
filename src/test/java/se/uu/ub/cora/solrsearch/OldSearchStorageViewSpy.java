package se.uu.ub.cora.solrsearch;

import java.util.ArrayList;
import java.util.List;

import se.uu.ub.cora.data.DataAtomic;
import se.uu.ub.cora.data.DataChild;
import se.uu.ub.cora.data.DataGroup;
import se.uu.ub.cora.searchstorage.SearchStorageView;

public class OldSearchStorageViewSpy implements SearchStorageView {

	public List<String> searchTermIds = new ArrayList<>();
	public String indexTypeToReturn = "indexTypeString";

	public List<String> collectIndexTermIds = new ArrayList<>();

	@Override
	public DataGroup getSearchTerm(String searchTermId) {
		searchTermIds.add(searchTermId);

		DataGroup searchTerm = createSearchTermWithId(searchTermId);
		if ("titleSearchTerm".equals(searchTermId)) {
			searchTerm.addChild(createIndexTermWithIndexTermId("titleIndexTerm"));
			searchTerm.addChild(createSearchTermType("final"));
		}
		if ("anUnindexedTerm".equals(searchTermId)) {
			searchTerm.addChild(createIndexTermWithIndexTermId("titleIndexTerm"));
			searchTerm.addChild(createSearchTermType("final"));
		}
		if ("linkedTextSearchTerm".equals(searchTermId)) {
			searchTerm.addChild(createSearchTermType("linkedData"));
			searchTerm.addChild(createLinkedOnWithIndexTermId("linkedTextIndexTerm"));
			searchTerm.addChild(createSearchInRecordTypeWithRecordTypeId("coraText"));
			searchTerm.addChild(createIndexTermWithIndexTermId("swedishIndexTerm"));

		}
		if ("authorSearchTerm".equals(searchTermId)) {
			searchTerm.addChild(createIndexTermWithIndexTermId("authorIndexTerm"));
			searchTerm.addChild(createSearchTermType("final"));
		}
		return searchTerm;
	}

	private DataChild createLinkedOnWithIndexTermId(String indexTermId) {
		DataGroup indexTerm = new OldDataGroupSpy("linkedOn");
		indexTerm.addChild(new OldDataAtomicSpy("linkedRecordType", "collectIndexTerm"));
		indexTerm.addChild(new OldDataAtomicSpy("linkedRecordId", indexTermId));
		return indexTerm;
	}

	private DataChild createSearchInRecordTypeWithRecordTypeId(String recordTypeId) {
		DataGroup searchInRecordType = new OldDataGroupSpy("searchInRecordType");
		searchInRecordType.addChild(new OldDataAtomicSpy("linkedRecordType", "recordType"));
		searchInRecordType.addChild(new OldDataAtomicSpy("linkedRecordId", recordTypeId));
		return searchInRecordType;
	}

	private DataAtomic createSearchTermType(String searchTermType) {
		return new OldDataAtomicSpy("searchTermType", searchTermType);
	}

	private DataGroup createIndexTermWithIndexTermId(String indexTermId) {
		DataGroup indexTerm = new OldDataGroupSpy("indexTerm");
		indexTerm.addChild(new OldDataAtomicSpy("linkedRecordType", "collectIndexTerm"));
		indexTerm.addChild(new OldDataAtomicSpy("linkedRecordId", indexTermId));
		return indexTerm;
	}

	private DataGroup createSearchTermWithId(String searchTermId) {
		DataGroup searchTerm = new OldDataGroupSpy("searchTerm");
		DataGroup recordInfo = new OldDataGroupSpy("recordInfo");
		recordInfo.addChild(new OldDataAtomicSpy("id", searchTermId));
		searchTerm.addChild(recordInfo);
		return searchTerm;
	}

	@Override
	public DataGroup getCollectIndexTerm(String collectIndexTermId) {
		collectIndexTermIds.add(collectIndexTermId);

		DataGroup titleIndexTerm = new OldDataGroupSpy("collectTerm");
		DataGroup extraData = new OldDataGroupSpy("extraData");
		titleIndexTerm.addChild(extraData);
		if ("titleIndexTerm".equals(collectIndexTermId)) {
			extraData.addChild(new OldDataAtomicSpy("indexFieldName", "title"));
			extraData.addChild(new OldDataAtomicSpy("indexType", indexTypeToReturn));
		}
		if ("authorIndexTerm".equals(collectIndexTermId)) {
			extraData.addChild(new OldDataAtomicSpy("indexFieldName", "author"));
			extraData.addChild(new OldDataAtomicSpy("indexType", indexTypeToReturn));
		}
		if ("linkedTextIndexTerm".equals(collectIndexTermId)) {
			extraData.addChild(new OldDataAtomicSpy("indexFieldName", "textId"));
			extraData.addChild(new OldDataAtomicSpy("indexType", "indexTypeString"));
		}
		if ("swedishIndexTerm".equals(collectIndexTermId)) {
			extraData.addChild(new OldDataAtomicSpy("indexFieldName", "swedish"));
			extraData.addChild(new OldDataAtomicSpy("indexType", "indexTypeText"));
		}

		return titleIndexTerm;
	}

}
