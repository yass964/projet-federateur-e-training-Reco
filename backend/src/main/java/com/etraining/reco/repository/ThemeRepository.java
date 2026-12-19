package com.etraining.reco.repository;

import com.etraining.reco.entity.Theme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ThemeRepository extends JpaRepository<Theme, Long> {

    /** Thèmes actifs avec leurs mots-clés en UNE requête (évite le problème des N+1 requêtes). */
    @Query("select distinct t from Theme t left join fetch t.keywords where t.active = true order by t.id")
    List<Theme> findActiveWithKeywords();

    /** Ids des 3 thèmes les plus demandés (vue v_popular_themes de la Séance 2) : sert au repli de l'IA. */
    @Query(value = "select theme_id from v_popular_themes limit 3", nativeQuery = true)
    List<Number> findPopularThemeIds();
}
