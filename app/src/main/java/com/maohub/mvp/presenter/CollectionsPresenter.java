package com.maohub.mvp.presenter;

import com.maohub.AppConfig;
import com.maohub.R;
import com.maohub.dao.DaoSession;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.mvp.contract.ICollectionsContract;
import com.maohub.mvp.model.Collection;
import com.maohub.mvp.presenter.base.BasePresenter;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import okhttp3.ResponseBody;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * Created by ThirtyDegreesRay on 2017/12/25 15:16:34
 */

public class CollectionsPresenter extends BasePresenter<ICollectionsContract.View>
        implements ICollectionsContract.Presenter {

    private ArrayList<Collection> collections;

    @Inject
    public CollectionsPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        loadCollections(false, 1);
    }

    @Override
    public void loadCollections(boolean isReload, int page) {
        mView.showLoading();
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                if (page > 1 && collections != null && collections.size() > 0) {
                    mView.showErrorToast(getErrorTip(error));
                } else {
                    mView.showLoadError(getErrorTip(error));
                }
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                try {
                    parsePageData(response.body().string(), page);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        };

        generalRxHttpExecute(forceNetWork -> getGitHubWebPageService().getCollections(forceNetWork, page),
                httpObserver, !isReload);
    }

    private void parsePageData(String page, int pageNum) {
        final boolean[] hasMore = {false};
        Observable.just(page)
                .map(s -> {
                    ArrayList<Collection> result = new ArrayList<>();
                    try {
                        Document doc = Jsoup.parse(s, AppConfig.GITHUB_BASE_URL);
                        result.addAll(getAllCollections(doc));
                        hasMore[0] = !doc.select("form.ajax-pagination-form").isEmpty();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    return result;
                })
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(results -> {
                    if(mView == null) return;
                    if(results.size() != 0){
                        if (collections == null || pageNum == 1) {
                            collections = results;
                        } else {
                            collections.addAll(results);
                        }
                        mView.hideLoading();
                        mView.setCanLoadMore(hasMore[0]);
                        mView.showCollections(collections);
                    } else if (pageNum > 1 && collections != null) {
                        mView.hideLoading();
                        mView.setCanLoadMore(false);
                    } else {
                        String errorTip = String.format(getString(R.string.github_page_parse_error),
                                getString(R.string.repo_collections));
                        mView.showLoadError(errorTip);
                        mView.hideLoading();
                    }
                });
    }

    private ArrayList<Collection> getTopCollections(Document doc){
        ArrayList<Collection> collections = new ArrayList<>();
        Elements elements = doc.getElementsByClass(
                "col-12 col-sm-6 col-md-4 mb-4");
        for (Element element : elements) {
            Element hrefElement = element.select("a").first();
            Element titleElement = element.select("a > p").first();
            Element descElement = element.select("a > p").last();
            String id = hrefElement.attr("href");
            id = id.substring(id.lastIndexOf("/") + 1);
            String title = titleElement.textNodes().get(0).toString();
            String desc = descElement.textNodes().get(0).toString();

//            List<TextNode> descTextNodes = descElement.textNodes();
//            int descIndex = descTextNodes.size() == 0 ? 0 : descTextNodes.size() - 1;
//            String desc = descTextNodes.get(descIndex).toString().trim();
            Collection collection = new Collection(id, title, desc);
            collections.add(collection);
        }
        return collections;
    }

    private ArrayList<Collection> getBellowCollections(Document doc){
        ArrayList<Collection> collections = new ArrayList<>();
        Elements elements = doc.getElementsByClass(
                "d-flex border-bottom border-gray-light pb-4 mb-5");
        for (Element element : elements) {
            Element titleElement = element.select("div > h2 > a").first();
            Element descElement = element.select("div").last();
            String id = titleElement.attr("href");
            id = id.substring(id.lastIndexOf("/") + 1);
            String title = titleElement.textNodes().get(0).toString();

            List<TextNode> descTextNodes = descElement.textNodes();
            int descIndex = descTextNodes.size() == 0 ? 0 : descTextNodes.size() - 1;
            String desc = descTextNodes.get(descIndex).toString().trim();
            Collection collection = new Collection(id, title, desc);
            collections.add(collection);
        }
        return collections;
    }
    
	private ArrayList<Collection> getAllCollections(Document doc){
    	ArrayList<Collection> collections = new ArrayList<>();
    	java.util.Set<String> ids = new java.util.HashSet<>();

    	for (Element a : doc.select("a.exploregrid-item")) {
        	String id = a.attr("href");
       	 id = id.substring(id.lastIndexOf("/") + 1);
        	Element title = a.select("p").first();
        	Element desc = a.select("p").last();
        	if (title == null || !ids.add(id)) continue;
        	collections.add(new Collection(id, title.text().trim(),
               	 desc == title ? "" : desc.text().trim()));
   	 }

    	for (Element article : doc.select("article")) {
        	Element a = article.select("h2 > a").first();
        	if (a == null) continue;
        	String id = a.attr("href");
        	id = id.substring(id.lastIndexOf("/") + 1);
        	if (!ids.add(id)) continue;
        	collections.add(new Collection(id, a.text().trim(),
                	a.parent().parent().ownText().trim()));
    	}
    	return collections;
    }

}
