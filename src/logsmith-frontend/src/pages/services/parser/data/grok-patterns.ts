export interface GrokPatternEntry {
  name: string
  category: string
  description: string
  regex: string
}

export const GROK_PATTERN_CATEGORIES = [
  'General',
  'Networking',
  'Dates & Time',
  'Paths',
  'URI',
  'Log Formats',
] as const

export const GROK_PATTERNS: GrokPatternEntry[] = [
  // General
  { name: 'USERNAME', category: 'General', description: 'Unix username', regex: '[a-zA-Z0-9._-]+' },
  { name: 'USER', category: 'General', description: 'Alias for USERNAME', regex: '%{USERNAME}' },
  { name: 'INT', category: 'General', description: 'Integer (positive or negative)', regex: '(?:[+-]?(?:[0-9]+))' },
  { name: 'BASE10NUM', category: 'General', description: 'Base-10 number with optional decimal', regex: '(?<![0-9.+-])(?>[+-]?(?:(?:[0-9]+(?:\\.[0-9]+)?)|(?:\\.[0-9]+)))' },
  { name: 'NUMBER', category: 'General', description: 'Integer or decimal number', regex: '(?:%{BASE10NUM})' },
  { name: 'BASE16NUM', category: 'General', description: 'Hexadecimal number', regex: '(?<![0-9A-Fa-f])(?:[+-]?(?:0x)?(?:[0-9A-Fa-f]+))' },
  { name: 'BASE16FLOAT', category: 'General', description: 'Hexadecimal float', regex: '\\b(?<![0-9A-Fa-f.])(?:[+-]?(?:0x)?(?:(?:[0-9A-Fa-f]+(?:\\.[0-9A-Fa-f]*)?)|(?:\\.[0-9A-Fa-f]+)))\\b' },
  { name: 'POSINT', category: 'General', description: 'Positive integer', regex: '\\b(?:[1-9][0-9]*)\\b' },
  { name: 'NONNEGINT', category: 'General', description: 'Non-negative integer (0+)', regex: '\\b(?:[0-9]+)\\b' },
  { name: 'WORD', category: 'General', description: 'Word characters (letters, digits, underscores)', regex: '\\b\\w+\\b' },
  { name: 'NOTSPACE', category: 'General', description: 'Non-whitespace characters', regex: '\\S+' },
  { name: 'SPACE', category: 'General', description: 'Whitespace', regex: '\\s*' },
  { name: 'DATA', category: 'General', description: 'Non-greedy match (any characters, including newlines)', regex: '[\\s\\S]*?' },
  { name: 'GREEDYDATA', category: 'General', description: 'Greedy match (everything remaining, including newlines)', regex: '[\\s\\S]*' },
  { name: 'QUOTEDSTRING', category: 'General', description: 'Quoted string (single, double, or backtick)', regex: '(?>(?<!\\\\)(?>"(?>\\\\.|[^\\\\"]+)+"|""|(?>\'(?>\\\\.|[^\\\\\']+)+\')|\'\'|(?>`(?>\\\\.|[^\\\\`]+)+`)|``))' },
  { name: 'QS', category: 'General', description: 'Alias for QUOTEDSTRING', regex: '%{QUOTEDSTRING}' },
  { name: 'UUID', category: 'General', description: 'UUID (8-4-4-4-12 hex)', regex: '[A-Fa-f0-9]{8}-(?:[A-Fa-f0-9]{4}-){3}[A-Fa-f0-9]{12}' },

  // Networking
  { name: 'CISCOMAC', category: 'Networking', description: 'Cisco MAC address (xxxx.xxxx.xxxx)', regex: '(?:(?:[A-Fa-f0-9]{4}\\.){2}[A-Fa-f0-9]{4})' },
  { name: 'WINDOWSMAC', category: 'Networking', description: 'Windows MAC address (xx-xx-xx-xx-xx-xx)', regex: '(?:(?:[A-Fa-f0-9]{2}-){5}[A-Fa-f0-9]{2})' },
  { name: 'COMMONMAC', category: 'Networking', description: 'Common MAC address (xx:xx:xx:xx:xx:xx)', regex: '(?:(?:[A-Fa-f0-9]{2}:){5}[A-Fa-f0-9]{2})' },
  { name: 'MAC', category: 'Networking', description: 'MAC address (any format)', regex: '(?:%{CISCOMAC}|%{WINDOWSMAC}|%{COMMONMAC})' },
  { name: 'IPV4', category: 'Networking', description: 'IPv4 address', regex: '(?<![0-9])(?:(?:25[0-5]|2[0-4][0-9]|[0-1]?[0-9]{1,2})[.](?:25[0-5]|2[0-4][0-9]|[0-1]?[0-9]{1,2})[.](?:25[0-5]|2[0-4][0-9]|[0-1]?[0-9]{1,2})[.](?:25[0-5]|2[0-4][0-9]|[0-1]?[0-9]{1,2}))(?![0-9])' },
  { name: 'IPV6', category: 'Networking', description: 'IPv6 address', regex: '((([0-9A-Fa-f]{1,4}:){7}([0-9A-Fa-f]{1,4}|:))|(([0-9A-Fa-f]{1,4}:){6}(:[0-9A-Fa-f]{1,4}|((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3})|:))|(([0-9A-Fa-f]{1,4}:){5}(((:[0-9A-Fa-f]{1,4}){1,2})|:((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3})|:))|(([0-9A-Fa-f]{1,4}:){4}(((:[0-9A-Fa-f]{1,4}){1,3})|((:[0-9A-Fa-f]{1,4})?:((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}))|:))|(([0-9A-Fa-f]{1,4}:){3}(((:[0-9A-Fa-f]{1,4}){1,4})|((:[0-9A-Fa-f]{1,4}){0,2}:((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}))|:))|(([0-9A-Fa-f]{1,4}:){2}(((:[0-9A-Fa-f]{1,4}){1,5})|((:[0-9A-Fa-f]{1,4}){0,3}:((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}))|:))|(([0-9A-Fa-f]{1,4}:){1}(((:[0-9A-Fa-f]{1,4}){1,6})|((:[0-9A-Fa-f]{1,4}){0,4}:((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}))|:))|(:(((:[0-9A-Fa-f]{1,4}){1,7})|((:[0-9A-Fa-f]{1,4}){0,5}:((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}))|:)))(%.+)?' },
  { name: 'IP', category: 'Networking', description: 'IPv4 or IPv6 address', regex: '(?:%{IPV6}|%{IPV4})' },
  { name: 'HOSTNAME', category: 'Networking', description: 'Hostname', regex: '\\b(?:[0-9A-Za-z][0-9A-Za-z-]{0,62})(?:\\.(?:[0-9A-Za-z][0-9A-Za-z-]{0,62}))*(\\.?|\\b)' },
  { name: 'HOST', category: 'Networking', description: 'Alias for HOSTNAME', regex: '%{HOSTNAME}' },
  { name: 'IPORHOST', category: 'Networking', description: 'IP address or hostname', regex: '(?:%{HOSTNAME}|%{IP})' },
  { name: 'HOSTPORT', category: 'Networking', description: 'Host:port combination', regex: '(?:%{IPORHOST}:%{POSINT:PORT})' },

  // Dates & Time
  { name: 'MONTH', category: 'Dates & Time', description: 'Month name (Jan-Dec, full or abbreviated)', regex: '\\b(?:Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\\b' },
  { name: 'MONTHNUM', category: 'Dates & Time', description: 'Month number (1-12, optional leading zero)', regex: '(?:0?[1-9]|1[0-2])' },
  { name: 'MONTHNUM2', category: 'Dates & Time', description: 'Month number (01-12, leading zero required)', regex: '(?:0[1-9]|1[0-2])' },
  { name: 'MONTHDAY', category: 'Dates & Time', description: 'Day of month (1-31)', regex: '(?:(?:0[1-9])|(?:[12][0-9])|(?:3[01])|[1-9])' },
  { name: 'DAY', category: 'Dates & Time', description: 'Day name (Mon-Sun, full or abbreviated)', regex: '(?:Mon(?:day)?|Tue(?:sday)?|Wed(?:nesday)?|Thu(?:rsday)?|Fri(?:day)?|Sat(?:urday)?|Sun(?:day)?)' },
  { name: 'YEAR', category: 'Dates & Time', description: 'Two or four digit year', regex: '(?>\\d\\d){1,2}' },
  { name: 'HOUR', category: 'Dates & Time', description: 'Hour (00-23)', regex: '(?:2[0123]|[01]?[0-9])' },
  { name: 'MINUTE', category: 'Dates & Time', description: 'Minute (00-59)', regex: '(?:[0-5][0-9])' },
  { name: 'SECOND', category: 'Dates & Time', description: 'Second (00-60, with optional fractional)', regex: '(?:(?:[0-5]?[0-9]|60)(?:[:.,][0-9]+)?)' },
  { name: 'TIME', category: 'Dates & Time', description: 'Time HH:MM:SS', regex: '(?!<[0-9])%{HOUR}:%{MINUTE}(?::%{SECOND})(?![0-9])' },
  { name: 'DATE_US', category: 'Dates & Time', description: 'US date format (MM/DD/YYYY)', regex: '%{MONTHNUM}[/-]%{MONTHDAY}[/-]%{YEAR}' },
  { name: 'DATE_EU', category: 'Dates & Time', description: 'EU date format (DD.MM.YYYY)', regex: '%{MONTHDAY}[./-]%{MONTHNUM}[./-]%{YEAR}' },
  { name: 'DATE', category: 'Dates & Time', description: 'Date (US or EU format)', regex: '%{DATE_US}|%{DATE_EU}' },
  { name: 'ISO8601_TIMEZONE', category: 'Dates & Time', description: 'ISO 8601 timezone offset (Z or +/-HH:MM)', regex: '(?:Z|[+-]%{HOUR}(?::?%{MINUTE}))' },
  { name: 'ISO8601_SECOND', category: 'Dates & Time', description: 'ISO 8601 second (includes leap second 60)', regex: '(?:%{SECOND}|60)' },
  { name: 'TIMESTAMP_ISO8601', category: 'Dates & Time', description: 'ISO 8601 timestamp', regex: '%{YEAR}-%{MONTHNUM}-%{MONTHDAY}[T ]%{HOUR}:?%{MINUTE}(?::?%{SECOND})?%{ISO8601_TIMEZONE}?' },
  { name: 'DATESTAMP', category: 'Dates & Time', description: 'Date with timestamp', regex: '%{DATE}[- ]%{TIME}' },
  { name: 'TZ', category: 'Dates & Time', description: 'Timezone abbreviation (PST, EST, UTC, etc.)', regex: '(?:[PMCE][SD]T|UTC)' },
  { name: 'DATESTAMP_RFC822', category: 'Dates & Time', description: 'RFC 822 datestamp (Day Month DD YYYY HH:MM:SS TZ)', regex: '%{DAY} %{MONTH} %{MONTHDAY} %{YEAR} %{TIME} %{TZ}' },
  { name: 'DATESTAMP_RFC2822', category: 'Dates & Time', description: 'RFC 2822 datestamp (Day, DD Month YYYY HH:MM:SS +ZZZZ)', regex: '%{DAY}, %{MONTHDAY} %{MONTH} %{YEAR} %{TIME} %{ISO8601_TIMEZONE}' },
  { name: 'DATESTAMP_OTHER', category: 'Dates & Time', description: 'Other datestamp (Day Month DD HH:MM:SS TZ YYYY)', regex: '%{DAY} %{MONTH} %{MONTHDAY} %{TIME} %{TZ} %{YEAR}' },
  { name: 'DATESTAMP_EVENTLOG', category: 'Dates & Time', description: 'Eventlog datestamp (YYYYMMDDHHmmss)', regex: '%{YEAR}%{MONTHNUM2}%{MONTHDAY}%{HOUR}%{MINUTE}%{SECOND}' },
  { name: 'HTTPDATE', category: 'Dates & Time', description: 'HTTP/Apache date (DD/Mon/YYYY:HH:MM:SS +ZZZZ)', regex: '%{MONTHDAY}/%{MONTH}/%{YEAR}:%{TIME} %{INT}' },

  // Paths
  { name: 'UNIXPATH', category: 'Paths', description: 'Unix file path', regex: '(?>/(?>[\\w_%!$@:.,~-]+|\\\\.)*)+' },
  { name: 'WINPATH', category: 'Paths', description: 'Windows file path', regex: '(?>[A-Za-z]+:|\\\\)(?:\\\\[^\\\\?*]*)+' },
  { name: 'PATH', category: 'Paths', description: 'Unix or Windows file path', regex: '(?:%{UNIXPATH}|%{WINPATH})' },
  { name: 'TTY', category: 'Paths', description: 'TTY device path', regex: '(?:/dev/(pts|tty([pq])?)(\\w+)?/?(?:[0-9]+))' },

  // URI
  { name: 'URIPROTO', category: 'URI', description: 'URI protocol/scheme', regex: '[A-Za-z]+(\\+[A-Za-z+]+)?' },
  { name: 'URIHOST', category: 'URI', description: 'URI host (with optional port)', regex: '%{IPORHOST}(?::%{POSINT:port})?' },
  { name: 'URIPATH', category: 'URI', description: 'URI path component', regex: '(?:/[A-Za-z0-9$.+!*\'(){},~:;=@#%_\\-]*)+' },
  { name: 'URIPARAM', category: 'URI', description: 'URI query parameters', regex: '\\?[A-Za-z0-9$.+!*\'|(){},~@#%&/=:;_?\\-\\[\\]]*' },
  { name: 'URIPATHPARAM', category: 'URI', description: 'URI path with parameters', regex: '%{URIPATH}(?:%{URIPARAM})?' },
  { name: 'URI', category: 'URI', description: 'Full URI', regex: '%{URIPROTO}://(?:%{USER}(?::[^@]*)?@)?(?:%{URIHOST})?(?:%{URIPATHPARAM})?' },

  // Log Formats
  { name: 'SYSLOGTIMESTAMP', category: 'Log Formats', description: 'Syslog timestamp (Mon DD HH:MM:SS)', regex: '%{MONTH} +%{MONTHDAY} %{TIME}' },
  { name: 'PROG', category: 'Log Formats', description: 'Program name', regex: '(?:[\\w._/%-]+)' },
  { name: 'SYSLOGPROG', category: 'Log Formats', description: 'Syslog program with optional PID', regex: '%{PROG:program}(?:\\[%{POSINT:pid}\\])?' },
  { name: 'SYSLOGHOST', category: 'Log Formats', description: 'Syslog hostname', regex: '%{IPORHOST}' },
  { name: 'SYSLOGFACILITY', category: 'Log Formats', description: 'Syslog facility.priority', regex: '<%{NONNEGINT:facility}.%{NONNEGINT:priority}>' },
  { name: 'SYSLOGBASE', category: 'Log Formats', description: 'Syslog base (timestamp + facility + host + program)', regex: '%{SYSLOGTIMESTAMP:timestamp} (?:%{SYSLOGFACILITY} )?%{SYSLOGHOST:logsource} %{SYSLOGPROG}:' },
  { name: 'MESSAGESLOG', category: 'Log Formats', description: 'Messages log format', regex: '%{SYSLOGBASE} %{DATA}' },
  { name: 'COMMONAPACHELOG', category: 'Log Formats', description: 'Apache common log format', regex: '%{IPORHOST:clientip} %{USER:ident} %{USER:auth} \\[%{HTTPDATE:timestamp}\\] "(?:%{WORD:verb} %{NOTSPACE:request}(?: HTTP/%{NUMBER:httpversion})?|%{DATA:rawrequest})" %{NUMBER:response} (?:%{NUMBER:bytes}|-)' },
  { name: 'COMBINEDAPACHELOG', category: 'Log Formats', description: 'Apache combined log format', regex: '%{COMMONAPACHELOG} %{QS:referrer} %{QS:agent}' },
  { name: 'COMMONAPACHELOG_DATATYPED', category: 'Log Formats', description: 'Apache common log format (with data types)', regex: '%{IPORHOST:clientip} %{USER:ident;boolean} %{USER:auth} \\[%{HTTPDATE:timestamp;date;dd/MMM/yyyy:HH:mm:ss Z}\\] "(?:%{WORD:verb;string} %{NOTSPACE:request}(?: HTTP/%{NUMBER:httpversion;float})?|%{DATA:rawrequest})" %{NUMBER:response;int} (?:%{NUMBER:bytes;long}|-)' },
  { name: 'LOGLEVEL', category: 'Log Formats', description: 'Log level (TRACE to FATAL, case-insensitive', regex: '([A|a]lert|ALERT|[T|t]race|TRACE|[D|d]ebug|DEBUG|[N|n]otice|NOTICE|[I|i]nfo|INFO|[W|w]arn?(?:ing)?|WARN?(?:ING)?|[E|e]rr?(?:or)?|ERR?(?:OR)?|[C|c]rit?(?:ical)?|CRIT?(?:ICAL)?|[F|f]atal|FATAL|[S|s]evere|SEVERE|EMERG(?:ENCY)?|[Ee]merg(?:ency)?)' },
]
