package com.maohub.mvp.presenter;

import com.maohub.AppConfig;
import com.maohub.R;
import com.maohub.dao.DaoSession;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.mvp.contract.ITopicsContract;
import com.maohub.mvp.model.Topic;
import com.maohub.mvp.presenter.base.BasePresenter;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.util.ArrayList;

import javax.inject.Inject;

import okhttp3.ResponseBody;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * Created by ThirtyDegreesRay on 2017/12/29 11:10:27
 */

public class TopicsPresenter extends BasePresenter<ITopicsContract.View>
        implements ITopicsContract.Presenter {

    private ArrayList<Topic> topics;

    @Inject
    public TopicsPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        loadTopics(false);
    }

    @Override
    public void loadTopics(boolean isReload) {
        mView.showLoading();
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                mView.showLoadError(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                try {
                    parsePageData(response.body().string());
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        };

        generalRxHttpExecute(forceNetWork -> getGitHubWebPageService().getTopics(forceNetWork),
                httpObserver, !isReload);

    }

    private void parsePageData(String page) {
        Observable.just(page)
                .map(s -> {
                    ArrayList<Topic> topics = new ArrayList<>();
                    try {
                        Document doc = Jsoup.parse(s, AppConfig.GITHUB_BASE_URL);
                        //top three topics
                        topics.addAll(getAllTopics(doc));
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    return topics;
                })
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(results -> {
                    if(mView == null) return;
                    if(results.size() != 0){
                        topics = results;
                        mView.hideLoading();
                        mView.showTopics(topics);
                    } else {
                        String errorTip = String.format(getString(R.string.github_page_parse_error),
                                getString(R.string.topics));
                        mView.showLoadError(errorTip);
                        mView.hideLoading();
                    }
                });
    }

    private ArrayList<Topic> getTopTopics(Document doc) throws Exception{
        ArrayList<Topic> topTopics = new ArrayList<>();
        Elements elements = doc.getElementsByClass("col-12 col-sm-6 col-md-4 mb-4");
        for (Element element : elements) {
            Element idElement = element.select("a").first();
            Element imageElement = element.select("a > img").first();
            Element titleElement = element.select("a > p").get(0);
            Element descElement = element.select("a > p").get(1);

            String id = idElement.attr("href");
            id = id.substring(id.lastIndexOf("/") + 1);
            String name = titleElement.textNodes().get(0).text();
            String desc = descElement.textNodes().get(0).text();
            String image = imageElement == null ? null : imageElement.attr("src");

            Topic topic = new Topic()
                    .setId(id)
                    .setName(name)
                    .setDesc(desc)
                    .setImage(image);
            topTopics.add(topic);
        }
        return topTopics;
    }

    private ArrayList<Topic> getFeaturedTopics(Document doc) throws Exception{
        ArrayList<Topic> topTopics = new ArrayList<>();
        Elements topElements = doc.getElementsByClass("py-4 border-bottom");
        for (Element element : topElements) {
            Element idElement = element.select("a").first();
            Element imageElement = element.select("a > img").first();
            Element titleElement = element.select("div > a > div > p").get(0);
            Element descElement = element.select("div > a > div > p").get(1);

            String id = idElement.attr("href");
            id = id.substring(id.lastIndexOf("/") + 1);
            String name = titleElement.textNodes().get(0).text();
            String desc = descElement.textNodes().get(0).text();
            String image = imageElement == null ? null : imageElement.attr("src");

            Topic topic = new Topic()
                    .setId(id)
                    .setName(name)
                    .setDesc(desc)
                    .setImage(image);
            topTopics.add(topic);
        }
        return topTopics;
    }

	private ArrayList<Topic> getAllTopics(Document doc){
    	ArrayList<Topic> result = new ArrayList<>();
    	java.util.Set<String> ids = new java.util.HashSet<>();
    	for (Element a : doc.select("a[href^=/topics/]")) {
        	String id = a.attr("href");
       	 id = id.substring(id.lastIndexOf("/") + 1);
        	if (id.isEmpty() || id.contains("?") || id.contains("#")) continue;

        	Element title = a.select("p, h1, h2, h3").first();
        	if (title == null) continue;
       	 Element desc = a.select("p").last();
      	  Element img = a.select("img").first();
       	 if (!ids.add(id)) continue;

        	result.add(new Topic()
                	.setId(id)
                	.setName(title.text().trim())
                	.setDesc(desc == null || desc == title ? "" : desc.text().trim())
                	.setImage(img == null ? null : img.attr("src")));
    	}
   	 return result;
	}
}
