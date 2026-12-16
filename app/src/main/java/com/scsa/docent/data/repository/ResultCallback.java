package com.scsa.docent.data.repository;

/**
 * Repository 결과를 ViewModel 로 전달하는 콜백 (메인 스레드에서 호출된다).
 * Retrofit 의 retrofit2.Callback 과 헷갈리지 않도록 이름을 ResultCallback 으로 했다.
 * 실패 시 e.getMessage() 는 서버가 보낸 문장 그대로라서 화면에 바로 보여 줘도 된다.
 */
public interface ResultCallback<T> {

    void onSuccess(T result);

    void onError(Exception e);
}
