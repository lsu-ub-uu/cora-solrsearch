package se.uu.ub.cora.solrindex;

import java.io.IOException;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrRequest;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.client.solrj.response.UpdateResponse;
import org.apache.solr.common.SolrInputDocument;
import org.apache.solr.common.params.SolrParams;
import org.apache.solr.common.util.NamedList;

import se.uu.ub.cora.testutils.mcr.MethodCallRecorder;
import se.uu.ub.cora.testutils.mrv.MethodReturnValues;

public class SolrClientSpy extends SolrClient {
	public MethodCallRecorder MCR = new MethodCallRecorder();
	public MethodReturnValues MRV = new MethodReturnValues();

	public SolrInputDocument document;
	public boolean committed = false;
	public SolrParams params;
	public QueryResponse queryResponse = new QueryResponse();
	public String deletedId = "";

	public SolrClientSpy() {
		MCR.useMRV(MRV);
		MRV.setDefaultReturnValuesSupplier("hasRepeatId", () -> false);
	}

	@Override
	public UpdateResponse add(SolrInputDocument doc) throws SolrServerException, IOException {
		return (UpdateResponse) MCR.addCallAndReturnFromMRV("doc", doc);
	}

	@Override
	public void close() throws IOException {
		MCR.addCall();
	}

	@Override
	public NamedList<Object> request(SolrRequest arg0, String arg1)
			throws SolrServerException, IOException {
		return (NamedList<Object>) MCR.addCallAndReturnFromMRV("arg0", arg0, "arg1", arg1);
	}

	@Override
	public UpdateResponse commit() throws SolrServerException, IOException {
		return (UpdateResponse) MCR.addCallAndReturnFromMRV();
	}

	@Override
	public QueryResponse query(SolrParams params) throws SolrServerException, IOException {
		return (QueryResponse) MCR.addCallAndReturnFromMRV("params", params);
	}

	@Override
	public UpdateResponse deleteById(String id) throws SolrServerException, IOException {
		return (UpdateResponse) MCR.addCallAndReturnFromMRV("id", id);
	}

}
