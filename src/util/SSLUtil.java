package util;

/*
* Classe utilitaire SSLUtil
*
* Cette classe permet de désactiver la vérification de sécurité HTTPS.
* Elle est utilisée lorsque l'application communique avec un serveur
* utilisant un certificat SSL auto-signé (généré avec OpenSSL).
*
* Par défaut, Java refuse ces certificats car ils ne sont pas reconnus
* par une autorité de certification (CA).
*
* Cette classe configure donc un "TrustManager" personnalisé qui accepte
* tous les certificats, afin de permettre la communication HTTPS en local.
*
* ATTENTION :
* Cette solution est uniquement destinée au développement (TP).
* Elle ne doit jamais être utilisée en production.
*/
import javax.net.ssl.*;
import java.security.cert.X509Certificate;
public class SSLUtil {
/*
* Méthode permettant de désactiver la vérification SSL
* pour toutes les connexions HTTPS de l'application.
*/
	public static void disableSSLVerification() throws Exception {
		// Création d’un TrustManager qui accepte tous les certificats
		TrustManager[] trustAllCerts = new TrustManager[]{
		new X509TrustManager() {
		// Retourne les autorités de certification acceptées (ici aucune restriction)
		public X509Certificate[] getAcceptedIssuers() {
		return null;
		}
		// Méthode appelée pour vérifier un certificat client (désactivée ici)
		public void checkClientTrusted(X509Certificate[] certs, String authType) {
		// Aucune vérification
		}
		// Méthode appelée pour vérifier un certificat serveur (désactivée ici)
		public void checkServerTrusted(X509Certificate[] certs, String authType) {
		// Aucune vérification
		}
		}
		};
		// Création du contexte SSL avec le TrustManager personnalisé
		SSLContext sc = SSLContext.getInstance("TLS");
		sc.init(null, trustAllCerts, new java.security.SecureRandom());
		// Application du contexte SSL à toutes les connexions HTTPS
		HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());
		// Désactivation de la vérification du nom d’hôte (hostname)
		HostnameVerifier allHostsValid = (hostname, session) -> true;
		HttpsURLConnection.setDefaultHostnameVerifier(allHostsValid);
		}
		}