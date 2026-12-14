/*
 * Copyright 2017, 2019, 2021 Uppsala University Library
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
package se.uu.ub.cora.solr;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertSame;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

public class SolrClientProviderTest {

	private SolrClientProviderImp solrClientProvider;
	private String baseUrl = "http://localhost:8983/solr/stuff";

	@BeforeMethod
	public void setUp() {
		solrClientProvider = SolrClientProviderImp.usingBaseUrl(baseUrl);
	}

	@Test
	public void testInit() {
		assertNotNull(solrClientProvider);
	}

	@Test
	public void testGetBaseURL() {
		assertEquals(solrClientProvider.getBaseURL(), baseUrl);
	}

	@Test
	public void testGetSolrClient() {
		SolrClient solrClient = solrClientProvider.getSolrClient();
		assertNotNull(solrClient);
	}

	@Test
	public void testGetSolrClientReturnsSameInstance() {
		SolrClient solrClient = solrClientProvider.getSolrClient();
		assertNotNull(solrClient);
		SolrClient solrClient2 = solrClientProvider.getSolrClient();

		assertSame(solrClient, solrClient2);
	}

	@Test
	public void testSolrClientBaseUrlSetCorrectly() {
		HttpSolrClient solrClient = (HttpSolrClient) solrClientProvider.getSolrClient();
		String urlSetInClient = solrClient.getBaseURL();
		assertEquals(urlSetInClient, baseUrl);
	}

	@Test
	public void testSolrCollectionSetCorrectly() {
		HttpSolrClient solrClient = (HttpSolrClient) solrClientProvider.getSolrClient();
		String urlSetInClient = solrClient.getDefaultCollection();
		assertEquals(urlSetInClient, "coracore");
	}
}
