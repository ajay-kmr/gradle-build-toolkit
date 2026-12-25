package dev.gradle.toolkit.multirepo

import dev.gradle.toolkit.multirepo.process.CommandLineMask
import spock.lang.Specification

class CommandLineMaskSpec extends Specification {
    def "hides values of separate arguments: #arguments"() {
        expect:
        CommandLineMask.mask(arguments) == expected

        where:
        arguments                                     | expected
        ['gradle', 'publish', '-Ppassword=a b"c\'d']  | 'gradle publish -Ppassword=***'
        ['gradle', '-Dkey=a=b', '--offline']          | 'gradle -Dkey=*** --offline'
        ['gradle', '-P', 'password=a b']              | 'gradle -P password=***'
        ['gradle', '--project-prop', 'password=a b']  | 'gradle --project-prop password=***'
        ['gradle', '--system-prop=password=a b']      | 'gradle --system-prop=password=***'
        ['gradle', '-Pflag', 'build']                 | 'gradle -Pflag build'
        ['git', 'fetch', 'https://me:s3@host/x.git']  | 'git fetch https://***@host/x.git'
        ['git', 'fetch', 'https://host/x.git', 'a@b'] | 'git fetch https://host/x.git a@b'
        ['git', 'commit', '-m', 'Set x=1']            | 'git commit -m Set x=1'
    }

    def "hides values inside a whole command line: #command"() {
        expect:
        CommandLineMask.mask(command) == expected

        where:
        command                                    | expected
        './gradlew x -Ppassword=abc && echo a=b'   | './gradlew x -Ppassword=*** && echo a=b'
        './gradlew "-Ppassword=a b" x'             | './gradlew "-Ppassword=***" x'
        "./gradlew '-Ppassword=a b' x"             | "./gradlew '-Ppassword=***' x"
        './gradlew "-Ppassword=a\\" b" x'          | './gradlew "-Ppassword=***" x'
        './gradlew -Ppassword="a b"c x'            | './gradlew -Ppassword=*** x'
        './gradlew -Ppassword="a\\" b" x'          | './gradlew -Ppassword=*** x'
        './gradlew -Ppassword=a\\ b x'             | './gradlew -Ppassword=*** x'
        './gradlew -P password=abc x'              | './gradlew -P password=*** x'
        './gradlew --project-prop password=abc x'  | './gradlew --project-prop password=*** x'
        './gradlew -P"password=a b" x'             | './gradlew -P"password=***" x'
        "./gradlew -D'a.b=c d' x"                  | "./gradlew -D'a.b=***' x"
        './gradlew -P"password"=abc x'             | './gradlew -P"password"=*** x'
        './gradlew --project-prop "password=a b"'  | './gradlew --project-prop "password=***"'
        "./gradlew --system-prop='password=a b' x" | "./gradlew --system-prop='password=***' x"
        'sh -c "./gradlew -P\\"password=a b\\" x"' | 'sh -c "./gradlew -P\\"password=***\\" x"'
        '""C:\\a b\\gradlew.bat" "-Pp=a b" x"'     | '""C:\\a b\\gradlew.bat" "-Pp=***" x"'
        './gradlew -Pa=1 -Pb="2 3" -Dc=4'          | './gradlew -Pa=*** -Pb=*** -Dc=***'
        './gradlew -Ppassword="never closed x'     | './gradlew -Ppassword=***'
        'mkdir -p a && echo b=c'                   | 'mkdir -p a && echo b=c'
        'git clone https://token@host/x.git'       | 'git clone https://***@host/x.git'
    }

    def "copes with very long values"() {
        given:
        String value = 'a\\b' * 100_000

        expect:
        CommandLineMask.mask(['gradle', '-Pcertificate=' + value]) == 'gradle -Pcertificate=***'
        CommandLineMask.mask('gradle -Pcertificate=' + 'a' * 300_000 + ' x') == 'gradle -Pcertificate=*** x'
    }
}
